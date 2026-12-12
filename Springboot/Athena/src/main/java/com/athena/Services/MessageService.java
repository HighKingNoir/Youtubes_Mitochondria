package com.athena.Services;

import com.athena.DTO.*;
import com.athena.Modal.Channel.Channel;
import com.athena.Modal.Channel.ChannelStatus;
import com.athena.Modal.Content.Buyer;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Content.ContentEnum;
import com.athena.Modal.Message.Message;
import com.athena.Modal.Message.MessageEnum;
import com.athena.Modal.Payment.Payment;
import com.athena.Modal.Payment.PaymentEnum;
import com.athena.Modal.User.Users;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.aggregation.AggregationUpdate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
public class MessageService {
    private final MongoDBService mongoDBService;

    public void disapprovedChannelMessage(String channelId, String channelOwnerId, String reason){
        Message message = buildMessages(
                MessageEnum.DisapprovedChannel,
                null,
                channelOwnerId,
                null,
                channelId
        );
        message.getExtraInfo().add(reason);
        mongoDBService.insert(message);
    }

    public void pendingRefundChannelMessage(String channelId, String channelOwnerId, String contentId, BigDecimal manaAmountRefunded){
        Message message = buildMessages(
                MessageEnum.ChannelPendingRefund,
                null,
                channelOwnerId,
                contentId,
                channelId
        );
        message.getExtraInfo().add(manaAmountRefunded.toPlainString());
        mongoDBService.insert(message);
    }

    public void refundChannelMessage(List<ReturnManaRecord> channelReturns, String transactionHash) {
        BulkOperations bulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);

        for (ReturnManaRecord returnManaRecord : channelReturns) {
            Message message = buildMessages(
                    MessageEnum.ChannelRefund,
                    transactionHash,
                    returnManaRecord.userID(),
                    returnManaRecord.contentId(),
                    returnManaRecord.channelId()
            );
            message.getExtraInfo().add(returnManaRecord.manaAmount().toPlainString());
            bulkOps.insert(message);
        }

        bulkOps.execute();
    }

    public void cancelPaymentChannelMessage(String channelId, String channelOwnerId, String contentId) {
        Message message = buildMessages(
                MessageEnum.PaymentCancellation,
                null,
                channelOwnerId,
                contentId,
                channelId
        );
        mongoDBService.insert(message);
    }

    public void refundMessage(List<ReturnManaRecord> bidReturns, String transactionHash) {
        BulkOperations bulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);

        for (ReturnManaRecord returnManaRecord : bidReturns) {
            Message message = buildMessages(
                    MessageEnum.Refund,
                    transactionHash,
                    returnManaRecord.userID(),
                    returnManaRecord.contentId(),
                    null
            );
            message.getExtraInfo().add(returnManaRecord.manaAmount().toPlainString());
            bulkOps.insert(message);
        }

        bulkOps.execute();
    }

    public void refundMessage(List<BidCancelledRecord> bidCancelledRecords) {
        BulkOperations bulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);

        for (BidCancelledRecord bidCancelledRecord : bidCancelledRecords) {
            Message message = buildMessages(
                    MessageEnum.Refund,
                    bidCancelledRecord.transactionHash(),
                    bidCancelledRecord.returnManaRecord().userID(),
                    bidCancelledRecord.returnManaRecord().contentId(),
                    null
            );
            message.getExtraInfo().add(bidCancelledRecord.returnManaRecord().manaAmount().toPlainString());
            bulkOps.insert(message);
        }

        bulkOps.execute();
    }

    public void warningMessage(List<Content> messageWarningContent) {
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);

        for (Content content : messageWarningContent) {
            Message message = buildMessages(
                    MessageEnum.WarningMessage,
                    null,
                    content.getCreatorId(),
                    content.getContentId(),
                    null
            );
            messageBulkOps.insert(message);
        }

        messageBulkOps.execute();
    }

    public void failedVideoMessage(List<Content> returnAllManaContent, List<Content> failedToSendEmailsContent) {
        BulkOperations contentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Content.class);
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);
        BulkOperations userBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Users.class);
        Map<String, Boolean> userMapper = new HashMap<>();

        for (Content content : returnAllManaContent) {
            processFailedVideoContent(
                    MessageEnum.FailedVideo,
                    content,
                    contentBulkOps,
                    messageBulkOps,
                    userBulkOps,
                    userMapper
            );
        }

        for (Content content : failedToSendEmailsContent) {
            processFailedVideoContent(
                    MessageEnum.FailedToSendEmails,
                    content,
                    contentBulkOps,
                    messageBulkOps,
                    userBulkOps,
                    userMapper
            );
        }

        contentBulkOps.execute();
        messageBulkOps.execute();
        userBulkOps.execute();
    }

    private void processFailedVideoContent(
            MessageEnum messageEnum,
            Content content,
            BulkOperations contentBulkOps,
            BulkOperations messageBulkOps,
            BulkOperations userBulkOps,
            Map<String, Boolean> userMapper
    ) {
        Query contentQuery = new Query(Criteria.where("_id").is(content.getContentId()));
        Update contentUpdate = new Update()
                .set("contentEnum", ContentEnum.Inactive)
                .set("contentReports", new ArrayList<>());

        Query userQuery = new Query(Criteria.where("_id").is(content.getCreatorId()));
        Update userUpdate = new Update();

        if(!userMapper.getOrDefault(content.getCreatorId(), false)){
            userMapper.put(content.getCreatorId(), true);
            userUpdate.set("isViolator", true);

            Query allUserContentQuery = new Query(Criteria.where("creatorId").is(content.getCreatorId()));
            Update allUserContentUpdate = new Update().set("isViolator", true);
            contentBulkOps.updateMulti(allUserContentQuery, allUserContentUpdate);
        }

        if (!content.getIsComplete()){
            userUpdate.inc("allowedDevelopingVideos", 1);
            contentUpdate.set("isComplete", true);
        }

        var message = buildMessages(
                messageEnum,
                null,
                content.getCreatorId(),
                content.getContentId(),
                null
        );

        messageBulkOps.insert(message);
        userBulkOps.updateOne(userQuery, userUpdate);
        contentBulkOps.updateOne(contentQuery, contentUpdate);
    }

    public void sentVideo(List<Content> contentList) {
        BulkOperations paymentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Payment.class);
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);

        Set<String> channelIds = contentList.stream()
                .filter(content -> !isAuction(content.getContentType()))
                .flatMap(content -> content.getBuyers().stream())
                .map(Buyer::getBuyerId)
                .collect(Collectors.toSet());

        Map<String, String> channelToOwnerMap = Collections.emptyMap();
        if (!channelIds.isEmpty()) {
            Query channelQuery = Query.query(Criteria.where("_id").in(channelIds));
            channelQuery.fields().include("_id").include("ownerId");

            channelToOwnerMap = mongoDBService.find(channelQuery, Channel.class)
                    .stream()
                    .collect(Collectors.toMap(
                            Channel::getChannelId,
                            Channel::getOwnerId,
                            (existing, _) -> existing
                    ));
        }

        for (Content content : contentList) {
            List<Buyer> buyers = content.getBuyers();
            if (isAuction(content.getContentType())) {
                for (Buyer buyer : buyers) {
                    Query query = new Query(Criteria.where("buyerId").is(buyer.getBuyerId())
                            .and("contentId").is(content.getContentId()));
                    Update update = new Update().set("status", PaymentEnum.Purchased);
                    paymentBulkOps.updateOne(query, update);

                    var Message = buildMessages(
                            MessageEnum.SentVideo,
                            null,
                            buyer.getBuyerId(),
                            content.getContentId(),
                            null
                    );

                    messageBulkOps.insert(Message);
                }
            } else {
                for (Buyer buyer : buyers) {
                    String ownerId = channelToOwnerMap.get(buyer.getBuyerId());
                    var message = buildMessages(
                            MessageEnum.SentVideo,
                            null,
                            ownerId,
                            content.getContentId(),
                            null
                    );

                    messageBulkOps.insert(message);
                }
            }
        }

        paymentBulkOps.execute();
        messageBulkOps.execute();
    }

    public void approvedChannelMessage(List<ApprovedChannelRecord> approvedChannelRecords) {
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);
        BulkOperations channelBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Channel.class);

        for (ApprovedChannelRecord approvedChannelRecord: approvedChannelRecords){
            var message = buildMessages(
                    MessageEnum.ApprovedChannel,
                    approvedChannelRecord.transactionHash(),
                    approvedChannelRecord.ownerId(),
                    null,
                    approvedChannelRecord.channelId()
            );
            messageBulkOps.insert(message);

            Query query = Query.query(Criteria.where("_id").is(approvedChannelRecord.channelId()));
            Update update = new Update().set("channelStatus", ChannelStatus.Approved)
                    .set("approvedDate", Instant.now());
            channelBulkOps.updateOne(query, update);
        }

        messageBulkOps.execute();
        channelBulkOps.execute();
    }

    public void successfulVideoMessage(List<Content> successfulVideoContent) {
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);
        BulkOperations contentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Content.class);

        List<String> userIds = successfulVideoContent.stream()
                .map(Content::getCreatorId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        for (String userId : userIds) {
            Query contentQuery = new Query(Criteria.where("creatorId").is(userId).and("isViolator").is(true));
            Update update = new Update().set("isViolator", false);
            contentBulkOps.updateOne(contentQuery, update);
        }

        for (Content content : successfulVideoContent) {
            Message message = buildMessages(
                    MessageEnum.SuccessfulVideo,
                    null,
                    content.getCreatorId(),
                    content.getContentId(),
                    null
            );
            messageBulkOps.insert(message);


            Query query = new Query(Criteria.where("_id").is(content.getContentId()));
            Update update = new Update()
                    .set("contentEnum", ContentEnum.Inactive)
                    .set("contentReports", new ArrayList<>());

            contentBulkOps.updateOne(query, update);
        }

        Query userQuery = new Query(Criteria.where("_id").in(userIds).and("isViolator").is(true));
        Update update = new Update().set("isViolator", false);
        mongoDBService.updateMulti(userQuery, update, Users.class);

        contentBulkOps.execute();
        messageBulkOps.execute();
    }

    public void archonPass(List<PassRecord> passRecords) {
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);
        BulkOperations userBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Users.class);

        for (PassRecord passRecord: passRecords){
            var Message = buildMessages(
                    MessageEnum.ArchonPass,
                    passRecord.transactionHash(),
                    passRecord.userId(),
                    null,
                    null
            );

            Query query = new Query(Criteria.where("_id").is(passRecord.userId()));
            Update update = new Update().set("broughtArchonPass", true);
            userBulkOps.updateOne(query, update);
            messageBulkOps.insert(Message);
        }
        userBulkOps.execute();
        messageBulkOps.execute();
    }

    public void masterPass(List<PassRecord> passRecords) {
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);
        BulkOperations userBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Users.class);

        for (PassRecord passRecord: passRecords){
            var Message = buildMessages(
                    MessageEnum.MasterPass,
                    passRecord.transactionHash(),
                    passRecord.userId(),
                    null,
                    null
            );

            Query query = new Query(Criteria.where("_id").is(passRecord.userId()));
            Update update = new Update().set("broughtMasterPass", true);
            userBulkOps.updateOne(query, update);
            messageBulkOps.insert(Message);
        }
        userBulkOps.execute();
        messageBulkOps.execute();
    }

    public void rankUpMessage(List<RankUpRecord> rankUpRecords) {
        if(rankUpRecords.isEmpty()) return;
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);
        BulkOperations userBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Users.class);

        for (RankUpRecord rankUpRecord : rankUpRecords) {
            Message message = buildMessages(
                    MessageEnum.RankUp,
                    null,
                    rankUpRecord.userId(),
                    null,
                    null
            );
            message.getExtraInfo().add(String.valueOf(rankUpRecord.rank()));
            messageBulkOps.insert(message);

            Query query = new Query(Criteria.where("_id").is(rankUpRecord.userId()));
            Update update = new Update().inc("rank", 1)
                    .inc("allowedDevelopingVideos", rankUpRecord.sivantisTokens());
            userBulkOps.updateOne(query, update);
        }

        messageBulkOps.execute();
        userBulkOps.execute();
    }

    public void youtubeEmailsMessage(List<Content> releaseEmailsContent) {
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);
        BulkOperations contentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Content.class);

        Set<String> auctionUserIds = new HashSet<>();
        Set<String> channelIds = new HashSet<>();

        for (Content content : releaseEmailsContent) {
            if (content.getBuyers() != null && !content.getBuyers().isEmpty()) {
                if (isAuction(content.getContentType())) {
                    int limit = Math.min(content.getBuyers().size(), content.getNumbBidders());
                    for (int i = 0; i < limit; i++) {
                        auctionUserIds.add(content.getBuyers().get(i).getBuyerId());
                    }
                } else {
                    for (Buyer buyer : content.getBuyers()) {
                        channelIds.add(buyer.getBuyerId());
                    }
                }
            }
        }

        Map<String, String> channelToOwnerMap = new HashMap<>();
        if (!channelIds.isEmpty()) {
            Query channelQuery = new Query(Criteria.where("_id").in(channelIds));
            channelQuery.fields().include("ownerId").include("_id");
            List<Channel> channels = mongoDBService.find(channelQuery, Channel.class);
            for (Channel channel : channels) {
                if (channel.getOwnerId() != null) {
                    channelToOwnerMap.put(channel.getChannelId(), channel.getOwnerId());
                }
            }
        }

        Set<String> allUserIdsToFetch = new HashSet<>(auctionUserIds);
        allUserIdsToFetch.addAll(channelToOwnerMap.values());

        Map<String, String> userToEmailMap = new HashMap<>();
        if (!allUserIdsToFetch.isEmpty()) {
            Query userQuery = new Query(Criteria.where("_id").in(allUserIdsToFetch));
            userQuery.fields().include("email").include("_id");
            List<Users> users = mongoDBService.find(userQuery, Users.class);
            for (Users user : users) {
                if (user.getEmail() != null) {
                    userToEmailMap.put(user.getUserId(), user.getEmail());
                }
            }
        }

        for (Content content : releaseEmailsContent) {
            Message message = buildMessages(
                    MessageEnum.YoutubeEmails,
                    null,
                    content.getCreatorId(),
                    content.getContentId(),
                    null
            );

            Set<String> uniqueEmailsForContent = new HashSet<>();

            if (content.getBuyers() != null && !content.getBuyers().isEmpty()) {
                if (isAuction(content.getContentType())) {
                    int limit = Math.min(content.getBuyers().size(), content.getNumbBidders());
                    for (int i = 0; i < limit; i++) {
                        String userId = content.getBuyers().get(i).getBuyerId();
                        String email = userToEmailMap.get(userId);
                        uniqueEmailsForContent.add(email);
                    }
                } else {
                    for (Buyer buyer : content.getBuyers()) {
                        String channelId = buyer.getBuyerId();
                        String ownerId = channelToOwnerMap.get(channelId);
                        if (ownerId != null) {
                            String email = userToEmailMap.get(ownerId);
                            uniqueEmailsForContent.add(email);
                        }
                    }
                }
            }
            message.getExtraInfo().addAll(uniqueEmailsForContent);

            Query contentQuery = new Query(Criteria.where("_id").is(content.getContentId()));
            Update contentUpdate = new Update();
            if (message.getExtraInfo().isEmpty()) {
                contentUpdate.set("sentEmails", true)
                        .set("contentEnum", ContentEnum.Inactive);
            } else {
                contentUpdate.set("contentEnum", ContentEnum.InProgress);
            }

            contentBulkOps.updateOne(contentQuery, contentUpdate);
            messageBulkOps.insert(message);
        }

        messageBulkOps.execute();
        contentBulkOps.execute();
    }

    public void paymentMessage(List<BidPurchasedRecord> bidPurchasedRecords) {
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);
        for (BidPurchasedRecord record : bidPurchasedRecords) {
            Message message = buildMessages(
                    MessageEnum.Payment,
                    record.payment().getTransactionHash(),
                    record.userId(),
                    record.payment().getContentId(),
                    null
            );
            message.getExtraInfo().add(record.payment().getManaAmount().toPlainString());
            message.getExtraInfo().add(record.payment().getDollarAmount().toPlainString());
            messageBulkOps.insert(message);
        }
        messageBulkOps.execute();

    }
    public void purchasedPaymentChannelMessage(List<ChannelPurchaseRecord> channelPurchaseRecords, String transactionHash) {
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);
        BulkOperations paymentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Payment.class);

        for (ChannelPurchaseRecord channelPurchaseRecord : channelPurchaseRecords) {
            var message = buildMessages(
                    MessageEnum.ChannelPayment,
                    transactionHash,
                    channelPurchaseRecord.channelOwnerId(),
                    channelPurchaseRecord.contentId(),
                    channelPurchaseRecord.channelId()
            );
            messageBulkOps.insert(message);

            Query query = new Query(Criteria.where("buyerId").is(channelPurchaseRecord.channelId())
                    .and("contentId").is(channelPurchaseRecord.contentId()));
            Update update = new Update().set("transactionHash", transactionHash)
                    .set("status", PaymentEnum.Purchased);
            paymentBulkOps.updateOne(query, update);
        }
        
        messageBulkOps.execute();
        paymentBulkOps.execute();
    }

    public void updatedWalletMessage(List<String> updatedPersonalWalletIds, String transactionHash) {
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);

        for (String userId : updatedPersonalWalletIds) {
            var message = buildMessages(
                    MessageEnum.UpdatedPersonalWallet,
                    transactionHash,
                    userId,
                    null,
                    null
            );
            messageBulkOps.insert(message);
        }
        messageBulkOps.execute();
    }

    public void successfulChannelNameChange(List<ChannelNameChangeRecord> channelNameChangeRecords, String transactionHash) {
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);
        BulkOperations channelBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Channel.class);

        for (ChannelNameChangeRecord channelNameChangeRecord : channelNameChangeRecords) {
            var message = buildMessages(
                    MessageEnum.ChangeChannelName,
                    transactionHash,
                    channelNameChangeRecord.ownerId(),
                    null,
                    channelNameChangeRecord.channelId()
            );
            messageBulkOps.insert(message);

            Query query = new Query(Criteria.where("_id").is(channelNameChangeRecord.channelId()));
            AggregationUpdate update = AggregationUpdate.update()
                    .set("channelName").toValue("$scheduledChannelName")
                    .unset("scheduledChannelName");
            channelBulkOps.updateOne(query, update);

        }
        messageBulkOps.execute();
        channelBulkOps.execute();
    }

    public void pendingPaymentChannelMessage(String channelId, String channelOwnerId, Payment payment, String contentId) {
        Message message = buildMessages(
                MessageEnum.ChannelPendingPayment,
                payment.getTransactionHash(),
                channelOwnerId,
                contentId,
                channelId
        );
        message.getExtraInfo().add(payment.getManaAmount().toPlainString());
        message.getExtraInfo().add(payment.getDollarAmount().toPlainString());
        mongoDBService.insert(message);
    }

    public void pendingPaymentBulkChannelMessage(String channelId, String channelOwnerId, List<PendingPaymentRecord> pendingPaymentRecords) {
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);

        for (PendingPaymentRecord pendingPaymentRecord : pendingPaymentRecords) {
            Message message = buildMessages(
                    MessageEnum.ChannelPendingPayment,
                    pendingPaymentRecord.payment().getTransactionHash(),
                    channelOwnerId,
                    pendingPaymentRecord.contentId(),
                    channelId
            );
            message.getExtraInfo().add(pendingPaymentRecord.payment().getManaAmount().toPlainString());
            message.getExtraInfo().add(pendingPaymentRecord.payment().getDollarAmount().toPlainString());
            messageBulkOps.insert(message);
        }
        messageBulkOps.execute();
    }

    public void updatedPaymentMessage(List<BidRaisedRecord> bidRaisedRecords) {
        BulkOperations messageBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Message.class);

        for (BidRaisedRecord record : bidRaisedRecords) {
            Message message = buildMessages(
                    MessageEnum.UpdatedPayment,
                    record.transactionHash(),
                    record.userId(),
                    record.contentId(),
                    null
            );

            message.getExtraInfo().add(record.manaEtherValue());
            message.getExtraInfo().add(record.dollarAmount());
            messageBulkOps.insert(message);
        }
        messageBulkOps.execute();
    }

    public void newUserMessage(String userId) {
        Message message = buildMessages(
                MessageEnum.NewUser,
                null,
                userId,
                null,
                null
        );
        mongoDBService.insert(message);
    }

    private boolean isAuction(String contentType){
        return contentType.equals("Invention") || contentType.equals("Innovation");
    }

    private Message buildMessages(
            MessageEnum messageEnum,
            String transactionHash,
            String userId,
            String contentId,
            String channelId
    ){
        return Message.builder()
                .messageId(ObjectId.get().toHexString())
                .userId(userId)
                .channelId(channelId)
                .contentId(contentId)
                .messageEnum(messageEnum)
                .transactionHash(transactionHash)
                .hasRead(false)
                .creationDate(Instant.now())
                .extraInfo(new ArrayList<>())
                .build();
    }

}
