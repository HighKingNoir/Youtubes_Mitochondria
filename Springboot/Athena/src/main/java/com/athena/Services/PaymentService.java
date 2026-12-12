package com.athena.Services;

import com.athena.DTO.*;
import com.athena.Modal.Blockchain.*;
import com.athena.Modal.Content.Buyer;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Payment.Payment;
import com.athena.Modal.Payment.PaymentEnum;
import com.athena.Modal.User.Users;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.aggregation.AggregationUpdate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import org.web3j.utils.Convert;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaymentService {
    private final MessageService messageService;
    private final MongoDBService mongoDBService;
    private final ManaPriceService manaPriceService;
    private final MultiSendHelperService multiSendHelperService;

    public final Double buyModifier = .1;
    public final Double auctionModifier = .02;

    public void archonPass(List<PassRecord> passRecords) {
        processPass(passRecords, true);
    }

    public void masterPass(List<PassRecord> passRecords) {
        processPass(passRecords, false);
    }

    public void purchaseContent(List<BidPaymentRequest> bidPaymentRequests) {
        Set<String> requestedUserIds = bidPaymentRequests.stream()
                .map(BidPaymentRequest::userId)
                .collect(Collectors.toSet());

        Query userQuery = new Query(Criteria.where("_id").in(requestedUserIds));
        userQuery.fields().include("_id");

        List<String> existingUserIds = mongoDBService.find(userQuery, Users.class).stream()
                .map(Users::getUserId)
                .toList();

        List<BidPaymentRequest> validRequests = bidPaymentRequests.stream()
                .filter(request -> existingUserIds.contains(request.userId()))
                .toList();

        if (validRequests.isEmpty()) {
            return;
        }

        BulkOperations paymentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Payment.class);
        BulkOperations contentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Content.class);
        List<BidPurchasedRecord> bidPurchasedRecords = new ArrayList<>();

        for (BidPaymentRequest bidPaymentRequest : validRequests) {
            BigDecimal manaEtherValue = Convert.fromWei(
                    new BigDecimal(bidPaymentRequest.manaAmount()),
                    Convert.Unit.ETHER
            );
            Double manaPrice = manaPriceService.latestValue;
            BigDecimal dollarAmount = manaEtherValue.multiply(BigDecimal.valueOf(manaPrice));
            Payment payment = Payment.builder()
                    .paymentId(ObjectId.get().toHexString())
                    .contentId(bidPaymentRequest.contentID())
                    .buyerId(bidPaymentRequest.userId())
                    .manaAmount(manaEtherValue)
                    .dollarAmount(dollarAmount)
                    .refundDate(null)
                    .paymentDate(Instant.now())
                    .status(PaymentEnum.PendingPurchase)
                    .manaToCreator(manaEtherValue.multiply(new BigDecimal("0.9")))
                    .transactionHash(bidPaymentRequest.transactionHash())
                    .build();
            Buyer newBuyer = new Buyer(bidPaymentRequest.userId(), manaEtherValue);
            Query query = new Query(Criteria.where("_id").is(bidPaymentRequest.contentID()));
            Update update = new Update().push("buyers").sort(Sort.by(Sort.Direction.DESC, "manaAmount")).each(newBuyer)
                    .inc("hype", dollarAmount.multiply(BigDecimal.valueOf(auctionModifier)));
            contentBulkOps.updateOne(query, update);
            paymentBulkOps.insert(payment);
            bidPurchasedRecords.add(new BidPurchasedRecord(bidPaymentRequest.userId(), payment));
        }
        paymentBulkOps.execute();
        contentBulkOps.execute();
        messageService.paymentMessage(bidPurchasedRecords);
    }

    public void updatePurchasedContent(List<BidPaymentRequest> bidPaymentRequests) {
        BulkOperations paymentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Payment.class);
        BulkOperations contentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Content.class);
        List<BidRaisedRecord> bidRaisedRecords = new ArrayList<>();

        List<Criteria> orCriteria = bidPaymentRequests.stream()
                .map(req -> Criteria.where("contentId").is(req.contentID())
                        .and("buyerId").is(req.userId()))
                .toList();

        if (orCriteria.isEmpty()) {
            return;
        }

        Query paymentQuery = new Query(new Criteria().orOperator(orCriteria.toArray(new Criteria[0])));

        List<Payment> existingPayments = mongoDBService.find(paymentQuery, Payment.class);
        Map<String, Payment> paymentMap = existingPayments.stream()
                .collect(Collectors.toMap(
                        p -> p.getContentId() + "_" + p.getBuyerId(),
                        p -> p,
                        (existing, _) -> existing
                ));


        for (BidPaymentRequest bidPaymentRequest : bidPaymentRequests) {
            BigDecimal manaEtherValue = Convert.fromWei(
                    new BigDecimal(bidPaymentRequest.manaAmount()),
                    Convert.Unit.ETHER
            );
            Double manaPrice = manaPriceService.latestValue;
            BigDecimal dollarAmount = manaEtherValue.multiply(BigDecimal.valueOf(manaPrice));

            String lookupKey = bidPaymentRequest.contentID() + "_" + bidPaymentRequest.userId();
            Payment payment = paymentMap.get(lookupKey);

            if (payment == null) {
                continue;
            }

            Update update = new Update().set("manaAmount", manaEtherValue)
                    .set("dollarAmount", dollarAmount)
                    .set("manaToCreator", manaEtherValue.multiply(new BigDecimal("0.9")))
                    .set("paymentDate", Instant.now())
                    .set("transactionHash", bidPaymentRequest.transactionHash());

            BigDecimal previousHypeValue = payment.getDollarAmount().multiply(BigDecimal.valueOf(auctionModifier));
            BigDecimal currentHypeValue = dollarAmount.multiply(BigDecimal.valueOf(auctionModifier));
            BigDecimal hypeDifference = currentHypeValue.subtract(previousHypeValue);

            Query contentQuery = new Query(
                    Criteria.where("_id").is(bidPaymentRequest.contentID())
                            .and("buyers.buyerId").is(bidPaymentRequest.userId())
            );

            // Use an Aggregation Pipeline update
            AggregationUpdate contentUpdate = AggregationUpdate.update()
                    .set("hype").toValue(
                            new Document("$add", List.of("$hype", hypeDifference))
                    )
                    // Step 1: Map through the array and update only the matching buyer's manaAmount
                    .set("buyers").toValue(
                            new Document("$map", new Document()
                                    .append("input", "$buyers")
                                    .append("as", "buyer")
                                    .append("in", new Document("$cond", List.of(
                                            new Document("$eq", List.of("$$buyer.buyerId", bidPaymentRequest.userId())),
                                            new Document("$mergeObjects", List.of(
                                                    "$$buyer",
                                                    new Document("manaAmount", manaEtherValue)
                                            )),
                                            "$$buyer"
                                    )))
                            )
                    )
                    // Step 2: Sort the updated 'buyers' array descending (-1) by manaAmount
                    .set("buyers").toValue(
                            new Document("$sortArray", new Document()
                                    .append("input", "$buyers")
                                    .append("sortBy", new Document("manaAmount", -1)) // -1 = DESC, 1 = ASC
                            )
                    );

            paymentBulkOps.updateOne(Query.query(Criteria.where("_id").is(payment.getPaymentId())), update);
            contentBulkOps.updateOne(contentQuery, contentUpdate);
            bidRaisedRecords.add(
                    new BidRaisedRecord(
                            bidPaymentRequest.userId(),
                            bidPaymentRequest.transactionHash(),
                            dollarAmount.toPlainString(),
                            manaEtherValue.toPlainString(),
                            payment.getContentId()
                    )
            );
        }
        paymentBulkOps.execute();
        contentBulkOps.execute();

        messageService.updatedPaymentMessage(bidRaisedRecords);
    }

    public void refundPurchasedContent(List<BidCancelledRecord> bidCancelledRecords) {
        BulkOperations paymentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Payment.class);
        BulkOperations contentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Content.class);

        List<Criteria> orCriteria = bidCancelledRecords.stream()
                .map(req -> Criteria.where("contentId").is(req.returnManaRecord().contentId())
                        .and("buyerId").is(req.returnManaRecord().userID()))
                .toList();

        if (orCriteria.isEmpty()) {
            return;
        }

        Query paymentQuery = new Query(new Criteria().orOperator(orCriteria.toArray(new Criteria[0])));

        List<Payment> existingPayments = mongoDBService.find(paymentQuery, Payment.class);
        Map<String, Payment> paymentMap = existingPayments.stream()
                .collect(Collectors.toMap(
                        p -> p.getContentId() + "_" + p.getBuyerId(),
                        p -> p,
                        (existing, _) -> existing
                ));

        for (BidCancelledRecord bidCancelledRecord : bidCancelledRecords) {
            String lookupKey = bidCancelledRecord.returnManaRecord().contentId() + "_" + bidCancelledRecord.returnManaRecord().userID();
            Payment payment = paymentMap.get(lookupKey);

            if (payment == null) {
                continue;
            }

            Update update = new Update().set("refundDate", Instant.now())
                    .set("dollarAmount", BigDecimal.ZERO)
                    .set("status", PaymentEnum.RefundedPurchase)
                    .set("transactionHash", bidCancelledRecord.transactionHash())
                    .set("manaAmount", BigDecimal.ZERO)
                    .set("manaToCreator", BigDecimal.ZERO);

            BigDecimal lostHypeValue = payment.getDollarAmount().multiply(BigDecimal.valueOf(auctionModifier)).negate();

            Query contentQuery = new Query(Criteria.where("_id").is(bidCancelledRecord.returnManaRecord().contentId()));
            Update contentUpdate = new Update()
                    .pull("buyers", new Query(Criteria.where("buyerId").is(bidCancelledRecord.returnManaRecord().userID())))
                    .inc("hype", lostHypeValue);
            contentBulkOps.updateOne(contentQuery, contentUpdate);
            paymentBulkOps.updateOne(Query.query(Criteria.where("_id").is(payment.getPaymentId())), update);

        }
        paymentBulkOps.execute();
        contentBulkOps.execute();
        messageService.refundMessage(bidCancelledRecords);
    }

    public void refundPurchasedContent(List<ReturnManaRecord> returnManaRecords, String transactionHash) {
        BulkOperations paymentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Payment.class);
        BulkOperations contentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Content.class);

        List<ReturnManaRecord> bidReturns = new ArrayList<>();
        List<ReturnManaRecord> channelReturns = new ArrayList<>();

        List<Criteria> pairCriteria = returnManaRecords.stream()
                .map(record -> {
                    String buyerId = record.channelId() != null ? record.channelId() : record.userID();
                    return Criteria.where("buyerId").is(buyerId)
                            .and("contentId").is(record.contentId());
                })
                .toList();
        Query query = new Query(new Criteria().orOperator(pairCriteria));
        query.fields().include("dollarAmount", "buyerId", "contentId");
        List<Payment> payments = mongoDBService.find(query, Payment.class);

        Map<String, ReturnManaRecord> lookupMap = returnManaRecords.stream()
                .collect(Collectors.toMap(
                        record -> {
                            String buyerId = record.channelId() != null ? record.channelId() : record.userID();
                            return buyerId + ":" + record.contentId();
                        },
                        record -> record,
                        (existing, _) -> existing
                ));

        Map<ReturnManaRecord, Payment> paymentMap = payments.stream()
                .filter(payment -> lookupMap.containsKey(payment.getBuyerId() + ":" + payment.getContentId()))
                .collect(Collectors.toMap(
                        payment -> lookupMap.get(payment.getBuyerId() + ":" + payment.getContentId()),
                        payment -> payment,
                        (existing, _) -> existing
                ));

        for (ReturnManaRecord returnManaRecord : returnManaRecords) {
            String buyerId;
            double modifier;
            if(returnManaRecord.channelId() != null){
                buyerId = returnManaRecord.channelId();
                modifier = buyModifier;
                channelReturns.add(returnManaRecord);
            } else {
                buyerId = returnManaRecord.userID();
                modifier = auctionModifier;
                bidReturns.add(returnManaRecord);
            }


            Query paymentQuery = new Query(Criteria.where("buyerId").is(buyerId)
                    .and("contentId").is(returnManaRecord.contentId()));
            Update paymentUpdate = new Update()
                    .set("refundDate", Instant.now())
                    .set("dollarAmount", BigDecimal.ZERO)
                    .set("manaAmount", BigDecimal.ZERO)
                    .set("manaToCreator", BigDecimal.ZERO)
                    .set("transactionHash",  transactionHash)
                    .set("status", PaymentEnum.RefundedPurchase);
            paymentBulkOps.updateOne(paymentQuery, paymentUpdate);

            BigDecimal lostHypeValue = paymentMap.get(returnManaRecord).getDollarAmount().multiply(BigDecimal.valueOf(modifier)).negate();

            Query contentQuery = new Query(Criteria.where("_id").is(returnManaRecord.contentId()));
            Update contentUpdate = new Update()
                    .pull("buyers", new Query(Criteria.where("buyerId").is(buyerId)))
                    .inc("hype", lostHypeValue);
            contentBulkOps.updateOne(contentQuery, contentUpdate);
        }

        paymentBulkOps.execute();
        contentBulkOps.execute();

        if (!channelReturns.isEmpty()) messageService.refundChannelMessage(channelReturns, transactionHash);
        if (!bidReturns.isEmpty()) messageService.refundMessage(bidReturns, transactionHash);
    }

    public void pendingChannelRefundPurchasedContent(String channelId, String channelOwnerId, String contentID) {
        Query query = new Query(Criteria.where("contentId").is(contentID)
                .and("buyerId").is(channelId));

        mongoDBService.findOptional(query, Payment.class).ifPresent(
                payment -> {
                    BigDecimal previousDollarAmount = payment.getDollarAmount();
                    BigDecimal previousManaAmount = payment.getManaAmount();

                    payment.setDollarAmount(BigDecimal.ZERO);
                    payment.setManaAmount(BigDecimal.ZERO);
                    payment.setManaToCreator(BigDecimal.ZERO);

                    BigDecimal lostHypeValue = previousDollarAmount.multiply(BigDecimal.valueOf(buyModifier)).negate();

                    Query contentQuery = new Query(Criteria.where("_id").is(contentID));
                    Update contentUpdate = new Update()
                            .pull("buyers", new Query(Criteria.where("buyerId").is(channelId)))
                            .inc("hype", lostHypeValue);
                    mongoDBService.updateFirst(contentQuery, contentUpdate, Content.class);
                    mongoDBService.save(payment);
                    messageService.pendingRefundChannelMessage(channelId, channelOwnerId, contentID, previousManaAmount);
                }
        );
    }

    private void processPass(List<PassRecord> passRecords, boolean isArchonPass) {
        List<String> uniqueUserIds = passRecords.stream()
                .map(PassRecord::userId)
                .distinct()
                .toList();

        if (uniqueUserIds.isEmpty()) {
            return;
        }
        Query userQuery = new Query(Criteria.where("_id").in(uniqueUserIds));

        List<Users> existingUsers = mongoDBService.find(userQuery, Users.class);
        Map<String, Users> userMap = existingUsers.stream()
                .collect(Collectors.toMap(
                        Users::getUserId,
                        u -> u,
                        (existing, _) -> existing
                ));

        List<ContractFunctionDetails> increaseCreatorRankFunctionDetails = new ArrayList<>();
        List<RankUpRecord> rankUpRecords = new ArrayList<>();

        int passHypeValue = isArchonPass ? 1000000 : 25000;

        for (PassRecord passRecord : passRecords) {
            Users user = userMap.get(passRecord.userId());
            user.setTotalHype(user.getTotalHype() + passHypeValue);
            while (user.getRank() < 11 && user.getTotalHype() >= rankValues(user.getRank())) {
                if (user.isContentCreator()) {
                    increaseCreatorRankFunctionDetails.add(
                            ContractFunctionDetails.builder()
                                    .userID(user.getUserId())
                                    .build()
                    );
                }
                user.setRank(user.getRank() + 1);
                RankUpRecord rankUpRecord = new RankUpRecord(user.getUserId(), user.getRank(), addSivantisTokens(user.getRank()));
                rankUpRecords.add(rankUpRecord);
            }
        }

        Update update = new Update().inc("totalHype", passHypeValue);
        mongoDBService.updateMulti(userQuery, update, Users.class);

        if(!increaseCreatorRankFunctionDetails.isEmpty()){
            ContractTransactionReceipt contractTransactionReceipt = multiSendHelperService.sendServerBatchCallTransaction(increaseCreatorRankFunctionDetails, ContractFunctionEnum.IncreaseCreatorRank, false);
            SivantisContractLogs increaseCreatorRankLog = SivantisContractLogs.builder()
                    .logId(ObjectId.get().toHexString())
                    .creationDate(Instant.now())
                    .contractEnum(ContractEnum.ServerBatchCall)
                    .contractTransactionReceipt(contractTransactionReceipt)
                    .contractFunctionDetails(increaseCreatorRankFunctionDetails)
                    .batchContractFunctionEnum(ContractFunctionEnum.IncreaseCreatorRank)
                    .transactionCount(increaseCreatorRankFunctionDetails.size())
                    .build();
            mongoDBService.insert(increaseCreatorRankLog);
        }

        messageService.rankUpMessage(rankUpRecords);
        if (isArchonPass) messageService.archonPass(passRecords);
        else messageService.masterPass(passRecords);
    }

    private double rankValues(Integer rank){
        switch (rank + 1) {
            case 2 -> {
                return  1000;
            }
            case 3 -> {
                return 5000;
            }
            case 4 -> {
                return 10000;
            }
            case 5 -> {
                return 25000;
            }
            case 6 -> {
                return 50000;
            }
            case 7 -> {
                return 100000;
            }
            case 8 -> {
                return  250000;
            }
            case 9-> {
                return 500000;
            }
            case 10 -> {
                return 1000000;
            }
        }
        return 999999999;
    }

    private Integer addSivantisTokens(Integer rank){
        int amount = 0;
        switch (rank) {
            case 2, 3, 4 -> amount = 1;
            case 5, 6, 7 -> amount =  2;
            case 8, 9, 10 -> amount = 3;
        }
        return amount;
    }
}
