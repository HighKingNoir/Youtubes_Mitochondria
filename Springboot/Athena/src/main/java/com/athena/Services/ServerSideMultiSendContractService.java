package com.athena.Services;

import com.athena.DTO.ChannelPurchaseRecord;
import com.athena.Modal.Blockchain.*;
import com.athena.Modal.Content.Buyer;
import com.athena.Modal.Content.Content;
import com.athena.DTO.RankUpRecord;
import com.athena.DTO.ReturnManaRecord;
import com.athena.Modal.Lease.LeaseType;
import com.athena.Modal.Payment.Payment;
import com.athena.Modal.Payment.PaymentEnum;
import com.athena.Modal.Transactions.*;
import com.athena.Modal.User.Users;
import com.athena.Modal.WatchNowPayLater.WatchNowPayLater;
import com.athena.Modal.WatchNowPayLater.WatchNowPayLaterEnum;
import com.athena.SmartContracts.InterfaceService.InterfaceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.aggregation.AggregationUpdate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ServerSideMultiSendContractService {
    private final MongoDBService mongoDBService;
    private final PaymentService paymentService;
    private final MessageService messageService;
    private final GasLimitService gasLimitService;
    private final TimedLeaseExecutor timedLeaseExecutor;
    private final MultiSendHelperService multiSendHelperService;

    public final BigInteger baseGas = BigInteger.valueOf(250000L);
    public final BigInteger GAS_LIMIT = BigInteger.valueOf(10000000L);

    @Value("${spring.profiles.active:dev}")
    private String environment;


    @EventListener(ApplicationReadyEvent.class)
    public void startWatcher() {
        boolean isDevEnv = "dev".equals(environment);
        Duration minDevDelay = Duration.ofSeconds(10);
        Duration maxDevDelay = Duration.ofSeconds(15);

        timedLeaseExecutor.start(
                LeaseType.PayForContentTransactions,
                this::runPayForContentJob,
                isDevEnv ? minDevDelay : Duration.ofMinutes(2),
                isDevEnv ? maxDevDelay : Duration.ofMinutes(3)
        );

        timedLeaseExecutor.start(
                LeaseType.WatchNowPayLaterTransactions,
                this::runWatchNowPayLaterJob,
                isDevEnv ? minDevDelay : Duration.ofMinutes(2),
                isDevEnv ? maxDevDelay : Duration.ofMinutes(3)
        );

        timedLeaseExecutor.start(
                LeaseType.ReturnBidsTransactions,
                this::runReturnBidsJob,
                isDevEnv ? minDevDelay : Duration.ofMinutes(10),
                isDevEnv ? maxDevDelay : Duration.ofMinutes(15)
        );


        timedLeaseExecutor.start(
                LeaseType.UpdateAverageWeeklyViewersTransactions,
                this::runUpdateAverageWeeklyViewersJob,
                isDevEnv ? minDevDelay : Duration.ofHours(1),
                isDevEnv ? maxDevDelay : Duration.ofHours(2)
        );

        timedLeaseExecutor.start(
                LeaseType.SendRefundPaymentTransactions,
                this::SendRefundPaymentJob,
                isDevEnv ? minDevDelay : Duration.ofMinutes(10),
                isDevEnv ? maxDevDelay : Duration.ofMinutes(15)
        );

        timedLeaseExecutor.start(
                LeaseType.SendWatchNowPayLaterRefundPaymentTransactions,
                this::sendWatchNowPayLaterRefundPaymentJob,
                isDevEnv ? minDevDelay : Duration.ofMinutes(10),
                isDevEnv ? maxDevDelay : Duration.ofMinutes(15)
        );

        timedLeaseExecutor.start(
                LeaseType.UpdatePersonalWalletTransactions,
                this::updatePersonalWalletJob,
                isDevEnv ? minDevDelay : Duration.ofMinutes(10),
                isDevEnv ? maxDevDelay : Duration.ofMinutes(15)
        );
    }

    private void runReturnBidsJob() {
        while (true){
                List<ReturnBidsTransaction> batch = mongoDBService.find(new Query().limit(50),
                        ReturnBidsTransaction.class
            );
            if(batch.isEmpty()) break;
            processReturnBidsJob(batch);
        }
    }

    private void processReturnBidsJob(List<ReturnBidsTransaction> batch) {
        BigInteger estimatedGas = baseGas;
        List<InterfaceService.ReturnBidsRequest> _request = new ArrayList<>();
        Map<String, List<ContractFunctionDetails>> returnBidsMapping = new HashMap<>();
        BulkOperations sivantisContractLogsBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, SivantisContractLogs.class);
        for (ReturnBidsTransaction returnBidsTransaction : batch) {
            BigInteger transactionGas = gasLimitService.getGasLimit(ContractFunctionEnum.ReturnBids, returnBidsTransaction.getContractFunctionDetails().size());
            if(transactionGas.compareTo(GAS_LIMIT) >= 0){
                List<ContractFunctionDetails> allDetails = returnBidsTransaction.getContractFunctionDetails();
                List<List<ContractFunctionDetails>> splitLists = new ArrayList<>();

                int numSplits = transactionGas.divide(GAS_LIMIT).intValue();
                int chunkSize = (int) Math.ceil((double) allDetails.size() / numSplits);

                for (int i = 0; i < allDetails.size(); i += chunkSize) {
                    List<ContractFunctionDetails> chunk = new ArrayList<>(
                            allDetails.subList(i, Math.min(allDetails.size(), i + chunkSize))
                    );
                    splitLists.add(chunk);
                }

                for (List<ContractFunctionDetails> splitList : splitLists) {
                    Map<String, List<ContractFunctionDetails>> splitReturnBidsMapping = new HashMap<>();
                    InterfaceService.ReturnBidsRequest _splitRequest = new InterfaceService.ReturnBidsRequest(
                            returnBidsTransaction.getContentId(),
                            splitList.stream().map(ContractFunctionDetails::userID).toList()
                    );
                    splitReturnBidsMapping.put(returnBidsTransaction.getContentId(), splitList);
                    ContractTransactionReceipt contractTransactionReceipt = sendServerBatchReturnBidsCallTransaction(List.of(_splitRequest));
                    SivantisContractLogs returnBidsLog = createServerReturnBidsBatchCallLog(splitReturnBidsMapping, contractTransactionReceipt);
                    sivantisContractLogsBulkOps.insert(returnBidsLog);

                    if (contractTransactionReceipt.contractStatusEnum().equals(ContractStatusEnum.Completed)) {
                        sendRefundPurchasedContentMessage(splitReturnBidsMapping, contractTransactionReceipt.transactionHash());
                    }
                }
                continue;
            }
            else if(estimatedGas.add(transactionGas).compareTo(GAS_LIMIT) >= 0){
                ContractTransactionReceipt contractTransactionReceipt = sendServerBatchReturnBidsCallTransaction(_request);
                SivantisContractLogs returnBidsLog = createServerReturnBidsBatchCallLog(returnBidsMapping, contractTransactionReceipt);
                sivantisContractLogsBulkOps.insert(returnBidsLog);
                if (contractTransactionReceipt.contractStatusEnum().equals(ContractStatusEnum.Completed)) {
                    sendRefundPurchasedContentMessage(returnBidsMapping, contractTransactionReceipt.transactionHash());
                }
                estimatedGas = baseGas;
                returnBidsMapping = new HashMap<>();
                _request = new ArrayList<>();
            }
            estimatedGas = estimatedGas.add(transactionGas);
            returnBidsMapping.put(returnBidsTransaction.getContentId(), returnBidsTransaction.getContractFunctionDetails());
            InterfaceService.ReturnBidsRequest returnBidsRequest = new InterfaceService.ReturnBidsRequest(
                    returnBidsTransaction.getContentId(),
                    returnBidsTransaction.getContractFunctionDetails().stream().map(ContractFunctionDetails::userID).toList()
            );
            _request.add(returnBidsRequest);
        }

        ContractTransactionReceipt contractTransactionReceipt = sendServerBatchReturnBidsCallTransaction(_request);
        SivantisContractLogs returnBidsLog = createServerReturnBidsBatchCallLog(returnBidsMapping, contractTransactionReceipt);
        sivantisContractLogsBulkOps.insert(returnBidsLog);

        if (contractTransactionReceipt.contractStatusEnum().equals(ContractStatusEnum.Completed)) {
            sendRefundPurchasedContentMessage(returnBidsMapping, contractTransactionReceipt.transactionHash());
        }
        sivantisContractLogsBulkOps.execute();

        List<String> idsToDelete = batch.stream()
                .map(ReturnBidsTransaction::getTransactionId)
                .toList();
        mongoDBService.deleteAllById(idsToDelete, ReturnBidsTransaction.class);
    }

    private void sendRefundPurchasedContentMessage(Map<String, List<ContractFunctionDetails>> returnBidsMapping, String transactionHash){
        List<ReturnManaRecord> returnManaRecords = new ArrayList<>();
        for(String contentId: returnBidsMapping.keySet()){
            for (ContractFunctionDetails detail: returnBidsMapping.get(contentId)){
                returnManaRecords.add(new ReturnManaRecord(detail.userID(), contentId, null, detail.manaAmount()));
            }
        }
        paymentService.refundPurchasedContent(returnManaRecords, transactionHash);
    }

    private void updatePersonalWalletJob() {
        int batchSize = multiSendHelperService.GAS_LIMIT.subtract(multiSendHelperService.baseGas).divide(
                gasLimitService.getGasLimit(ContractFunctionEnum.UpdatePersonalWallet, 1)).intValue();
        while (true){
            List<UpdatePersonalWalletTransaction> batch = mongoDBService.find(new Query().limit(batchSize),
                    UpdatePersonalWalletTransaction.class
            );
            if(batch.isEmpty()) break;
            processUpdatePersonalWalletJob(batch);
        }
    }

    private void processUpdatePersonalWalletJob(List<UpdatePersonalWalletTransaction> batch) {
        List<ContractFunctionDetails> contractFunctionDetails = new ArrayList<>();

        for (UpdatePersonalWalletTransaction updatePersonalWalletTransaction : batch) {
            contractFunctionDetails.add(updatePersonalWalletTransaction.getContractFunctionDetails());
        }

        ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(contractFunctionDetails, ContractFunctionEnum.UpdatePersonalWallet);
        SivantisContractLogs updatePersonalWalletLog = createServerBatchCallLog(contractFunctionDetails, contractTransactionReceipt, ContractFunctionEnum.UpdatePersonalWallet);
        mongoDBService.insert(updatePersonalWalletLog);

        List<String> idsToDelete = batch.stream()
                .map(UpdatePersonalWalletTransaction::getTransactionId)
                .toList();
        mongoDBService.deleteAllById(idsToDelete, UpdatePersonalWalletTransaction.class);

        if (contractTransactionReceipt.contractStatusEnum().equals(ContractStatusEnum.Completed)) {
            List<String> userIds = batch.stream()
                    .map(UpdatePersonalWalletTransaction::getContractFunctionDetails)
                    .filter(Objects::nonNull)
                    .map(ContractFunctionDetails::userID)
                    .toList();

            BulkOperations userBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Users.class);
            for (String userId : userIds) {
                Query query = new Query(Criteria.where("_id").is(userId));
                AggregationUpdate update = AggregationUpdate.update()
                        .set("personalWallet").toValue("$scheduledPersonalWallet")
                        .unset("scheduledPersonalWallet");
                userBulkOps.updateOne(query, update);
            }
            userBulkOps.execute();
            messageService.updatedWalletMessage(userIds, contractTransactionReceipt.transactionHash());
        }
    }

    private void sendWatchNowPayLaterRefundPaymentJob() {
        int batchSize = multiSendHelperService.GAS_LIMIT.subtract(multiSendHelperService.baseGas).divide(
                gasLimitService.getGasLimit(ContractFunctionEnum.SendWatchNowPayLaterRefundPayment, 1)).intValue();
        while (true){
            List<SendWatchNowPayLaterRefundPaymentTransactions> batch = mongoDBService.find(
                    new Query().with(Sort.by(Sort.Direction.ASC, "contractFunctionDetails.channelId")).limit(batchSize),
                    SendWatchNowPayLaterRefundPaymentTransactions.class
            );
            if(batch.isEmpty()) break;
            processWatchNowPayLaterRefundPaymentJob(batch);
        }
    }

    private void processWatchNowPayLaterRefundPaymentJob(List<SendWatchNowPayLaterRefundPaymentTransactions> batch) {
        List<ContractFunctionDetails> contractFunctionDetails = new ArrayList<>();

        for (SendWatchNowPayLaterRefundPaymentTransactions sendWatchNowPayLaterRefundPaymentTransaction : batch) {
            contractFunctionDetails.add(sendWatchNowPayLaterRefundPaymentTransaction.getContractFunctionDetails());
        }

        ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(contractFunctionDetails, ContractFunctionEnum.SendWatchNowPayLaterRefundPayment);
        SivantisContractLogs sendWatchNowPayLaterRefundPaymentLog = createServerBatchCallLog(contractFunctionDetails, contractTransactionReceipt, ContractFunctionEnum.SendWatchNowPayLaterRefundPayment);
        mongoDBService.insert(sendWatchNowPayLaterRefundPaymentLog);

        List<String> idsToDelete = batch.stream()
                .map(SendWatchNowPayLaterRefundPaymentTransactions::getTransactionId)
                .toList();
        mongoDBService.deleteAllById(idsToDelete, SendWatchNowPayLaterRefundPaymentTransactions.class);

        List<ReturnManaRecord> channelRefundRecords = new ArrayList<>();
        BulkOperations paymentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Payment.class);
        BulkOperations watchNowPayLaterBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, WatchNowPayLater.class);
        if (contractTransactionReceipt.contractStatusEnum().equals(ContractStatusEnum.Completed)) {
            for (SendWatchNowPayLaterRefundPaymentTransactions sendWatchNowPayLaterRefundPaymentTransaction : batch) {
                ContractFunctionDetails contractFunctionDetail =  sendWatchNowPayLaterRefundPaymentTransaction.getContractFunctionDetails();
                channelRefundRecords.add(new ReturnManaRecord(
                        contractFunctionDetail.channelOwnerId(),
                        contractFunctionDetail.contentID(),
                        contractFunctionDetail.channelId(),
                        contractFunctionDetail.manaAmount()
                ));

                Query query = new Query(Criteria.where("buyerId").is(contractFunctionDetail.channelId())
                        .and("contentId").is(contractFunctionDetail.contentID()));
                Update update = new Update().set("transactionHash", contractTransactionReceipt.transactionHash())
                        .set("status", PaymentEnum.RefundedPurchase)
                        .set("refundDate", Instant.now());
                paymentBulkOps.updateOne(query, update);

                Query watchNowPayLaterQuery = new Query(Criteria.where("channelId").is(contractFunctionDetail.channelId())
                        .and("contentID").is(contractFunctionDetail.contentID()));
                watchNowPayLaterBulkOps.remove(watchNowPayLaterQuery);
            }
            messageService.refundChannelMessage(channelRefundRecords, contractTransactionReceipt.transactionHash());
            paymentBulkOps.execute();
            watchNowPayLaterBulkOps.execute();
        }
    }

    private void SendRefundPaymentJob() {
        int batchSize = multiSendHelperService.GAS_LIMIT.subtract(multiSendHelperService.baseGas).divide(
                gasLimitService.getGasLimit(ContractFunctionEnum.SendRefundPayment, 1)).intValue();
        while (true){
            List<SendRefundPaymentTransaction> batch = mongoDBService.find(
                    new Query().with(Sort.by(Sort.Direction.ASC, "contractFunctionDetails.channelId")).limit(batchSize),
                    SendRefundPaymentTransaction.class
            );
            if(batch.isEmpty()) break;
            processSendRefundPaymentJob(batch);
        }
    }

    private void processSendRefundPaymentJob(List<SendRefundPaymentTransaction> batch) {
        List<ContractFunctionDetails> contractFunctionDetails = new ArrayList<>();

        for (SendRefundPaymentTransaction sendRefundPaymentTransaction : batch) {
            contractFunctionDetails.add(sendRefundPaymentTransaction.getContractFunctionDetails());
        }

        ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(contractFunctionDetails, ContractFunctionEnum.SendRefundPayment);
        SivantisContractLogs sendRefundPaymentLog = createServerBatchCallLog(contractFunctionDetails, contractTransactionReceipt, ContractFunctionEnum.SendRefundPayment);
        mongoDBService.insert(sendRefundPaymentLog);

        List<String> idsToDelete = batch.stream()
                .map(SendRefundPaymentTransaction::getTransactionId)
                .toList();
        mongoDBService.deleteAllById(idsToDelete, SendRefundPaymentTransaction.class);

        List<ReturnManaRecord> channelRefundRecords = new ArrayList<>();
        BulkOperations paymentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Payment.class);
        if (contractTransactionReceipt.contractStatusEnum().equals(ContractStatusEnum.Completed)) {
            for (SendRefundPaymentTransaction sendRefundPaymentTransaction : batch) {
                ContractFunctionDetails contractFunctionDetail =  sendRefundPaymentTransaction.getContractFunctionDetails();
                channelRefundRecords.add(new ReturnManaRecord(
                        contractFunctionDetail.channelOwnerId(),
                        contractFunctionDetail.contentID(),
                        contractFunctionDetail.channelId(),
                        contractFunctionDetail.manaAmount()
                ));

                Query query = new Query(Criteria.where("buyerId").is(contractFunctionDetail.channelId())
                        .and("contentId").is(contractFunctionDetail.contentID()));
                Update update = new Update().set("transactionHash", contractTransactionReceipt.transactionHash())
                        .set("status", PaymentEnum.RefundedPurchase)
                        .set("refundDate", Instant.now());
                paymentBulkOps.updateOne(query, update);

            }
            messageService.refundChannelMessage(channelRefundRecords, contractTransactionReceipt.transactionHash());
            paymentBulkOps.execute();
        }
    }

    private void runUpdateAverageWeeklyViewersJob() {
        int batchSize = multiSendHelperService.GAS_LIMIT.subtract(multiSendHelperService.baseGas).divide(
                gasLimitService.getGasLimit(ContractFunctionEnum.UpdateAverageWeeklyViewers, 1)).intValue();
        while (true){
            List<UpdateAverageWeeklyViewersTransactions> batch = mongoDBService.find(new Query().limit(batchSize),
                    UpdateAverageWeeklyViewersTransactions.class
            );
            if(batch.isEmpty()) break;
            processUpdateAverageWeeklyViewers(batch);
        }
    }

    private void processUpdateAverageWeeklyViewers(List<UpdateAverageWeeklyViewersTransactions> batch) {
        List<ContractFunctionDetails> contractFunctionDetails = new ArrayList<>();

        for (UpdateAverageWeeklyViewersTransactions updateAverageWeeklyViewersTransactions : batch) {
            contractFunctionDetails.add(updateAverageWeeklyViewersTransactions.getContractFunctionDetails());
        }

        ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(contractFunctionDetails, ContractFunctionEnum.UpdateAverageWeeklyViewers);
        SivantisContractLogs updateAverageWeeklyViewersLog = createServerBatchCallLog(contractFunctionDetails, contractTransactionReceipt, ContractFunctionEnum.UpdateAverageWeeklyViewers);
        mongoDBService.insert(updateAverageWeeklyViewersLog);

        List<String> idsToDelete = batch.stream()
                .map(UpdateAverageWeeklyViewersTransactions::getTransactionId)
                .toList();
        mongoDBService.deleteAllById(idsToDelete, UpdateAverageWeeklyViewersTransactions.class);
    }

    private void runWatchNowPayLaterJob() {
        int batchSize = multiSendHelperService.GAS_LIMIT.subtract(multiSendHelperService.baseGas).divide(
                gasLimitService.getGasLimit(ContractFunctionEnum.WatchNowPayLater, 1)).intValue();
        while (true){
            List<WatchNowPayLaterTransaction> batch = mongoDBService.find(
                    new Query().with(Sort.by(Sort.Direction.ASC, "contractFunctionDetails.channelId")).limit(batchSize),
                    WatchNowPayLaterTransaction.class
            );
            if(batch.isEmpty()) break;
            processWatchNowPayLaterPurchases(batch);
        }
    }

    private void processWatchNowPayLaterPurchases(List<WatchNowPayLaterTransaction> batch) {
        List<ContractFunctionDetails> contractFunctionDetails = new ArrayList<>();

        for (WatchNowPayLaterTransaction watchNowPayLaterTransaction : batch) {
            contractFunctionDetails.add(watchNowPayLaterTransaction.getContractFunctionDetails());
        }

        ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(contractFunctionDetails, ContractFunctionEnum.WatchNowPayLater);
        SivantisContractLogs watchNowPayLaterLog = createServerBatchCallLog(contractFunctionDetails, contractTransactionReceipt, ContractFunctionEnum.WatchNowPayLater);
        mongoDBService.insert(watchNowPayLaterLog);

        List<String> idsToDelete = batch.stream()
                .map(WatchNowPayLaterTransaction::getTransactionId)
                .toList();
        mongoDBService.deleteAllById(idsToDelete, WatchNowPayLaterTransaction.class);

        List<ChannelPurchaseRecord> channelPurchaseRecords =  new ArrayList<>();
        if (contractTransactionReceipt.contractStatusEnum().equals(ContractStatusEnum.Completed)) {
            for (WatchNowPayLaterTransaction watchNowPayLaterTransaction : batch) {
                ContractFunctionDetails details = watchNowPayLaterTransaction.getContractFunctionDetails();
                channelPurchaseRecords.add(new ChannelPurchaseRecord(
                        details.channelId(),
                        details.contentID(),
                        details.channelOwnerId()
                ));
            }

            messageService.purchasedPaymentChannelMessage(channelPurchaseRecords, contractTransactionReceipt.transactionHash());
        }
    }

    private void runPayForContentJob() {
        int batchSize = multiSendHelperService.GAS_LIMIT.subtract(multiSendHelperService.baseGas).divide(
                gasLimitService.getGasLimit(ContractFunctionEnum.PayForContent, 1)).intValue();

        while (true){
            List<PayForContentTransaction> batch = mongoDBService.find(
                    new Query().with(Sort.by(Sort.Direction.ASC, "contractFunctionDetails.channelId")).limit(batchSize),
                    PayForContentTransaction.class
            );
            if(batch.isEmpty()){
                break;
            }
            processContentPurchases(batch);
        }
    }

    private void processContentPurchases(List<PayForContentTransaction> batch) {
        List<ContractFunctionDetails> contractFunctionDetails = new ArrayList<>();

        for (PayForContentTransaction payForContentTransaction : batch) {
            contractFunctionDetails.add(payForContentTransaction.getContractFunctionDetails());
        }

        ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(contractFunctionDetails, ContractFunctionEnum.PayForContent);
        SivantisContractLogs payForContentLog = createServerBatchCallLog(contractFunctionDetails, contractTransactionReceipt, ContractFunctionEnum.PayForContent);
        mongoDBService.insert(payForContentLog);

        List<String> idsToDelete = batch.stream()
                .map(PayForContentTransaction::getTransactionId)
                .toList();
        mongoDBService.deleteAllById(idsToDelete, PayForContentTransaction.class);

        List<ChannelPurchaseRecord> channelPurchaseRecords =  new ArrayList<>();
        if (contractTransactionReceipt.contractStatusEnum().equals(ContractStatusEnum.Completed)) {
            for (PayForContentTransaction payForContentTransaction : batch) {
                ContractFunctionDetails details = payForContentTransaction.getContractFunctionDetails();
                channelPurchaseRecords.add(new ChannelPurchaseRecord(
                        details.channelId(),
                        details.contentID(),
                        details.channelOwnerId()
                ));
            }

            messageService.purchasedPaymentChannelMessage(channelPurchaseRecords, contractTransactionReceipt.transactionHash());
        }

    }

    public void watchNowPayLaterPaymentsMultiCall(List<WatchNowPayLater> watchNowPayLaterPayments) {
        BulkOperations watchNowPayLaterBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, WatchNowPayLater.class);

        Map<String, WatchNowPayLater> lookupMap = watchNowPayLaterPayments.stream()
                .collect(Collectors.toMap(
                        p -> p.getContentID() + "|" + p.getChannelId(),
                        p -> p,
                        (existing, _) -> existing
                ));

        var contractFunctionDetailsList = new ArrayList<ContractFunctionDetails>();
        for (WatchNowPayLater watchNowPayLater : watchNowPayLaterPayments) {
            contractFunctionDetailsList.add(ContractFunctionDetails.builder()
                    .contentID(watchNowPayLater.getContentID())
                    .channelId(watchNowPayLater.getChannelId())
                    .build()
            );
        }

        ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(contractFunctionDetailsList, ContractFunctionEnum.WatchNowPayLaterPayment);
        SivantisContractLogs watchNowPayLaterPaymentLog = createServerBatchCallLog(contractFunctionDetailsList, contractTransactionReceipt, ContractFunctionEnum.WatchNowPayLaterPayment);
        mongoDBService.insert(watchNowPayLaterPaymentLog);

        if (contractTransactionReceipt.contractStatusEnum().equals(ContractStatusEnum.Completed)) {
            for (ContractFunctionDetails contractFunctionDetails : contractFunctionDetailsList) {
                String lookupKey = contractFunctionDetails.contentID() + "|" + contractFunctionDetails.channelId();
                WatchNowPayLater watchNowPayLater = lookupMap.get(lookupKey);

                Query query = Query.query(Criteria.where("_id").is(watchNowPayLater.getWatchNowPlayLaterId()));
                Update update = new Update().inc("paymentsLeft", -1);

                var paymentsLeft = watchNowPayLater.getPaymentsLeft() - 1;
                watchNowPayLater.setPaymentsLeft(paymentsLeft);
                if (paymentsLeft == 0) {
                    update.set("watchNowPayLaterEnum", WatchNowPayLaterEnum.Paid);
                } else {
                    update.set("nextPaymentDate", watchNowPayLater.getNextPaymentDate().plus(7, ChronoUnit.DAYS));
                }
                watchNowPayLaterBulkOps.updateOne(query, update);
            }
            watchNowPayLaterBulkOps.execute();
        }

    }


    public void sendWeeklyManaMultiCall(List<String> contentCreatorIds){
        if (contentCreatorIds.isEmpty()) {
            return;
        }
        List<ContractFunctionDetails> contractFunctionDetails = new ArrayList<>();
        for (String contentCreatorId : contentCreatorIds) {
            contractFunctionDetails.add(ContractFunctionDetails.builder()
                    .userID(contentCreatorId)
                    .build());
        }

        ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(contractFunctionDetails, ContractFunctionEnum.SendWeeklyMana);
        SivantisContractLogs sendWeeklyManaLog = createServerBatchCallLog(contractFunctionDetails, contractTransactionReceipt, ContractFunctionEnum.SendWeeklyMana);
        mongoDBService.insert(sendWeeklyManaLog);
    }

    public void returnAllManaMultiCall(List<Content> allContentNeedingReturn) {
        var setAuctionToNotPurchasableFunctionDetailsList = new ArrayList<ContractFunctionDetails>();

        BulkOperations returnBidsBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, ReturnBidsTransaction.class);
        BulkOperations sendRefundPaymentTransactionBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, SendRefundPaymentTransaction.class);
        BulkOperations sendWatchNowPayLaterRefundPaymentTransactionsBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, SendWatchNowPayLaterRefundPaymentTransactions.class);

        boolean hasReturnBids = false;
        boolean sendRefundPaymentTransactions = false;
        boolean sendWatchNowPayLaterRefundPaymentTransactions = false;

        for (Content content : allContentNeedingReturn) {
            List<Buyer> buyers = content.getBuyers();
            if(isAuction(content.getContentType())) {
                if (!buyers.isEmpty() && buyers.size() > content.getNumbBidders()) {
                    hasReturnBids = true;
                    List<ContractFunctionDetails> returnBidFunctionDetailsList = new ArrayList<>();
                    for (int index = content.getNumbBidders(); index < buyers.size(); index++) {
                        var returnBidFunctionDetails = ContractFunctionDetails.builder()
                                .userID(buyers.get(index).getBuyerId())
                                .manaAmount(buyers.get(index).getManaAmount())
                                .build();
                        returnBidFunctionDetailsList.add(returnBidFunctionDetails);
                    }
                    ReturnBidsTransaction returnBidsTransaction = ReturnBidsTransaction.builder()
                            .transactionId(ObjectId.get().toHexString())
                            .contentId(content.getContentId())
                            .contractFunctionDetails(returnBidFunctionDetailsList)
                            .build();
                    returnBidsBulkOps.insert(returnBidsTransaction);
                }
                setAuctionToNotPurchasableFunctionDetailsList.add(ContractFunctionDetails.builder()
                        .contentID(content.getContentId())
                        .build()
                );
            } else {
                if (buyers != null && !buyers.isEmpty()) {
                    Set<String> allBuyerIds = buyers.stream()
                            .map(Buyer::getBuyerId)
                            .collect(Collectors.toSet());

                    Query query = new Query(Criteria.where("contentID").is(content.getContentId())
                            .and("channelId").in(allBuyerIds));
                    query.fields().include("channelId");
                    List<WatchNowPayLater> existingRecords = mongoDBService.find(query, WatchNowPayLater.class);

                    Set<String> watchNowPayLaterList = existingRecords.stream()
                            .map(WatchNowPayLater::getChannelId)
                            .collect(Collectors.toSet());

                    for (Buyer buyer : buyers) {
                        if (watchNowPayLaterList.contains(buyer.getBuyerId())) {
                            sendWatchNowPayLaterRefundPaymentTransactions = true;
                            var details = ContractFunctionDetails.builder()
                                    .contentID(content.getContentId())
                                    .channelId(buyer.getBuyerId())
                                    .userID(content.getCreatorId())
                                    .manaAmount(buyer.getManaAmount())
                                    .build();
                            sendWatchNowPayLaterRefundPaymentTransactionsBulkOps.insert(SendWatchNowPayLaterRefundPaymentTransactions.builder()
                                    .transactionId(ObjectId.get().toHexString())
                                    .contractFunctionDetails(details)
                                    .build());
                        } else {
                            sendRefundPaymentTransactions = true;
                            var details = ContractFunctionDetails.builder()
                                    .contentID(content.getContentId())
                                    .userID(content.getCreatorId())
                                    .channelId(buyer.getBuyerId())
                                    .manaAmount(buyer.getManaAmount())
                                    .build();
                            sendRefundPaymentTransactionBulkOps.insert(SendRefundPaymentTransaction.builder()
                                    .transactionId(ObjectId.get().toHexString())
                                    .contractFunctionDetails(details)
                                    .build());
                        }
                    }
                }
            }
        }
        if (hasReturnBids) returnBidsBulkOps.execute();
        if (!setAuctionToNotPurchasableFunctionDetailsList.isEmpty()) {
            ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(setAuctionToNotPurchasableFunctionDetailsList, ContractFunctionEnum.SetAuctionToNotPurchasable);
            SivantisContractLogs setAuctionToNotPurchasableLog = createServerBatchCallLog(setAuctionToNotPurchasableFunctionDetailsList, contractTransactionReceipt, ContractFunctionEnum.SetAuctionToNotPurchasable);
            mongoDBService.insert(setAuctionToNotPurchasableLog);
        }
        if(sendRefundPaymentTransactions) sendRefundPaymentTransactionBulkOps.execute();
        if(sendWatchNowPayLaterRefundPaymentTransactions) sendWatchNowPayLaterRefundPaymentTransactionsBulkOps.execute();
    }


    public void successfulVideoMultiCall(List<Content> successfulVideoContent) {
        messageService.successfulVideoMessage(successfulVideoContent);
        List<ContractFunctionDetails> sendManaFunctionDetails = new ArrayList<>();
        List<ContractFunctionDetails> increaseCreatorRankFunctionDetails = new ArrayList<>();

        List<String> userIds = successfulVideoContent.stream()
                .map(Content::getCreatorId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        Query query = new Query(Criteria.where("_id").in(userIds));
        query.fields().include("_id").include("rank").include("isContentCreator").include("totalHype");
        List<Users> users = mongoDBService.find(query, Users.class);

        Map<String, Users> userMap = users.stream()
                .collect(Collectors.toMap(Users::getUserId, user -> user));

        for (Content content : successfulVideoContent) {
            Users creator = userMap.get(content.getCreatorId());
            creator.setTotalHype(creator.getTotalHype() +  content.getHype().doubleValue());

            if (isAuction(content.getContentType()) && !content.getBuyers().isEmpty()) {
                BigDecimal totalEarnings = content.getBuyers().stream()
                        .map(Buyer::getManaAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                sendManaFunctionDetails.add(ContractFunctionDetails.builder()
                        .contentID(content.getContentId())
                        .contractFunctionEnum(ContractFunctionEnum.SendMana)
                        .manaAmount(totalEarnings)
                        .build());
            }
        }

        BulkOperations userBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Users.class);
        List<RankUpRecord> rankUpRecords = new ArrayList<>();
        for (Users user : users) {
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
            Query userQuery = new Query(Criteria.where("_id").is(user.getUserId()));
            Update userUpdate = new Update().set("totalHype", user.getTotalHype());
            userBulkOps.updateOne(userQuery, userUpdate);
        }
        userBulkOps.execute();
        if (!rankUpRecords.isEmpty()) messageService.rankUpMessage(rankUpRecords);
        if (!sendManaFunctionDetails.isEmpty()) {
            ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(sendManaFunctionDetails, ContractFunctionEnum.SendMana);
            SivantisContractLogs sendManaLog = createServerBatchCallLog(sendManaFunctionDetails, contractTransactionReceipt, ContractFunctionEnum.SendMana);
            if (contractTransactionReceipt.contractStatusEnum().equals(ContractStatusEnum.Completed)) {
                BigDecimal manaAmount = getManaAmount(sendManaFunctionDetails);
                sendManaLog.setTotalManaAmount(manaAmount);
                sendManaLog.setManaToCompany(manaAmount.divide(BigDecimal.valueOf(10), RoundingMode.UP));
            }
            mongoDBService.insert(sendManaLog);
        }

        if (!increaseCreatorRankFunctionDetails.isEmpty()) {
            ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(increaseCreatorRankFunctionDetails, ContractFunctionEnum.IncreaseCreatorRank);
            SivantisContractLogs increaseCreatorRankLog = createServerBatchCallLog(increaseCreatorRankFunctionDetails, contractTransactionReceipt, ContractFunctionEnum.IncreaseCreatorRank);
            mongoDBService.insert(increaseCreatorRankLog);
        }
    }

    public void releaseEmailsMultiCall(List<Content> releaseEmailsContent) {
        BulkOperations returnBidsBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, ReturnBidsTransaction.class);
        BulkOperations paymentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Payment.class);
        boolean hasReturnBids = false;
        boolean hasPayments = false;
        var setAuctionToNotPurchasableFunctionDetailsList = new ArrayList<ContractFunctionDetails>();
        for(Content content : releaseEmailsContent){
            var contentId = content.getContentId();
            if (isAuction(content.getContentType())) {
                List<Buyer> buyers = content.getBuyers();
                if (!buyers.isEmpty()) hasPayments = true;
                int winningBiddersCount = Math.min(content.getNumbBidders(), buyers.size());
                for (int i = 0; i < winningBiddersCount; i++) {
                    Query query = new Query(Criteria.where("contentId").is(contentId).and("buyerId").is(buyers.get(i).getBuyerId()));
                    Update buyerUpdate = new Update().set("status", PaymentEnum.Purchased);
                    paymentBulkOps.updateOne(query, buyerUpdate);
                }

                if (buyers.size() > winningBiddersCount) {
                    hasReturnBids = true;
                    List<ContractFunctionDetails> returnBidFunctionDetailsList = new ArrayList<>();
                    for (int index = winningBiddersCount; index < buyers.size(); index++) {
                        var returnBidFunctionDetails = ContractFunctionDetails.builder()
                                .userID(buyers.get(index).getBuyerId())
                                .manaAmount(buyers.get(index).getManaAmount())
                                .build();
                        returnBidFunctionDetailsList.add(returnBidFunctionDetails);
                    }
                    ReturnBidsTransaction returnBidsTransaction = ReturnBidsTransaction.builder()
                            .transactionId(ObjectId.get().toHexString())
                            .contentId(contentId)
                            .contractFunctionDetails(returnBidFunctionDetailsList)
                            .build();
                    returnBidsBulkOps.insert(returnBidsTransaction);
                }
                setAuctionToNotPurchasableFunctionDetailsList.add(ContractFunctionDetails.builder()
                        .contentID(contentId)
                        .build()
                );
            }
        }
        messageService.youtubeEmailsMessage(releaseEmailsContent);
        if (hasPayments) paymentBulkOps.execute();
        if (hasReturnBids) returnBidsBulkOps.execute();
        if (!setAuctionToNotPurchasableFunctionDetailsList.isEmpty()) {
            ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(setAuctionToNotPurchasableFunctionDetailsList, ContractFunctionEnum.SetAuctionToNotPurchasable);
            SivantisContractLogs setAuctionToNotPurchasableLog = createServerBatchCallLog(setAuctionToNotPurchasableFunctionDetailsList, contractTransactionReceipt, ContractFunctionEnum.SetAuctionToNotPurchasable);
            mongoDBService.insert(setAuctionToNotPurchasableLog);
        }
    }

    private ContractTransactionReceipt sendServerBatchCallTransaction(List<ContractFunctionDetails> contractFunctionDetails, ContractFunctionEnum contractFunctionEnum){
        return multiSendHelperService.sendServerBatchCallTransaction(contractFunctionDetails, contractFunctionEnum, false);
    }

    private ContractTransactionReceipt sendServerBatchReturnBidsCallTransaction(List<InterfaceService.ReturnBidsRequest> returnBidsRequests){
        return multiSendHelperService.sendServerBatchReturnBidsCallTransaction(returnBidsRequests, false);
    }

    private SivantisContractLogs createServerBatchCallLog(List<ContractFunctionDetails> contractFunctionDetails, ContractTransactionReceipt contractTransactionReceipt, ContractFunctionEnum contractFunctionEnum){
        return SivantisContractLogs.builder()
                .logId(ObjectId.get().toHexString())
                .creationDate(Instant.now())
                .contractEnum(ContractEnum.ServerBatchCall)
                .contractTransactionReceipt(contractTransactionReceipt)
                .contractFunctionDetails(contractFunctionDetails)
                .batchContractFunctionEnum(contractFunctionEnum)
                .transactionCount(contractFunctionDetails.size())
                .build();
    }

    private SivantisContractLogs createServerReturnBidsBatchCallLog(Map<String, List<ContractFunctionDetails>> returnBidsMapping, ContractTransactionReceipt contractTransactionReceipt){
        int totalSize = returnBidsMapping.values().stream()
                .mapToInt(List::size)
                .sum();

        return SivantisContractLogs.builder()
                .logId(ObjectId.get().toHexString())
                .creationDate(Instant.now())
                .contractEnum(ContractEnum.ServerBatchCall)
                .contractTransactionReceipt(contractTransactionReceipt)
                .returnBidsMapping(returnBidsMapping)
                .batchContractFunctionEnum(ContractFunctionEnum.ReturnBids)
                .transactionCount(totalSize)
                .build();
    }

    private BigDecimal getManaAmount(List<ContractFunctionDetails> functionDetails){
        return functionDetails.stream()
                .map(ContractFunctionDetails::manaAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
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
            case 11 -> amount = 10^3;
        }
        return amount;
    }

    private boolean isAuction(String contentType){
        return contentType.equals("Invention") || contentType.equals("Innovation");
    }
}
