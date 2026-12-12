package com.athena.Services;

import com.athena.DTO.*;
import com.athena.Exception.SivantisException;
import com.athena.Modal.Blockchain.*;
import com.athena.Modal.Channel.Channel;
import com.athena.Modal.Channel.ChannelStatus;
import com.athena.Modal.Channel.StreamerInfo;
import com.athena.Modal.Content.Buyer;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Content.ContentEnum;
import com.athena.Modal.Content.ContentReport;
import com.athena.Modal.Transactions.ReturnBidsTransaction;
import com.athena.Modal.Transactions.SendRefundPaymentTransaction;
import com.athena.Modal.Transactions.SendWatchNowPayLaterRefundPaymentTransactions;
import com.athena.Modal.User.Users;
import com.athena.Modal.WatchNowPayLater.WatchNowPayLater;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.web3j.abi.datatypes.Utf8String;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class AdminService {
    private final ChannelService channelService;
    private final MongoDBService mongoDBService;
    private final MessageService messageService;
    private final MultiSendHelperService multiSendHelperService;
    private final ContractServiceInterface contractServiceInterface;

    public Content resolveReport(ResolveReportRequest resolveReportRequest) {
        BulkOperations sendRefundPaymentTransactionBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, SendRefundPaymentTransaction.class);
        BulkOperations sendWatchNowPayLaterRefundPaymentTransactionsBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, SendWatchNowPayLaterRefundPaymentTransactions.class);

        boolean sendRefundPaymentTransactions = false;
        boolean sendWatchNowPayLaterRefundPaymentTransactions = false;

        Query query = new Query(Criteria.where("_id").is(resolveReportRequest.contentID()));
        Content content = mongoDBService.findOptional(query, Content.class).orElseThrow(() -> new SivantisException("Content not found"));

        if (isAuction(content.getContentType())){
            List<ContractFunctionDetails> returnBidFunctionDetailsList = new ArrayList<>();
            for (String userId : resolveReportRequest.reporterIDs()) {
                var returnBidFunctionDetails = ContractFunctionDetails.builder()
                        .userID(userId)
                        .manaAmount(content.getBuyers().stream()
                                .filter(buyer -> userId.equals(buyer.getBuyerId()))
                                .map(Buyer::getManaAmount)
                                .findFirst()
                                .orElse(BigDecimal.ZERO))
                        .build();
                returnBidFunctionDetailsList.add(returnBidFunctionDetails);
            }
            ReturnBidsTransaction returnBidsTransaction = ReturnBidsTransaction.builder()
                    .transactionId(ObjectId.get().toHexString())
                    .contentId(content.getContentId())
                    .contractFunctionDetails(returnBidFunctionDetailsList)
                    .build();
            mongoDBService.insert(returnBidsTransaction);

        } else {
            Query channelQuery = Query.query(Criteria.where("ownerId").in(resolveReportRequest.reporterIDs()));
            channelQuery.fields().include("_id").include("ownerId");

            Map<String, String> ownerToChannelMap = mongoDBService.find(channelQuery, Channel.class)
                    .stream()
                    .collect(Collectors.toMap(
                            Channel::getOwnerId,
                            Channel::getChannelId,
                            (existing, _) -> existing
                    ));


            Query watchNowPayLaterQuery = new Query(Criteria.where("contentID").is(content.getContentId())
                    .and("channelId").in(ownerToChannelMap.values()));
            watchNowPayLaterQuery.fields().include("channelId");
            List<WatchNowPayLater> existingRecords = mongoDBService.find(watchNowPayLaterQuery, WatchNowPayLater.class);

            Set<String> watchNowPayLaterList = existingRecords.stream()
                    .map(WatchNowPayLater::getChannelId)
                    .collect(Collectors.toSet());

            for (String userId : resolveReportRequest.reporterIDs()) {
                if (watchNowPayLaterList.contains(ownerToChannelMap.get(userId))) {
                    sendWatchNowPayLaterRefundPaymentTransactions = true;
                    var details = ContractFunctionDetails.builder()
                            .contentID(content.getContentId())
                            .channelId(ownerToChannelMap.get(userId))
                            .userID(content.getCreatorId())
                            .manaAmount(content.getBuyers().stream()
                                    .filter(buyer -> ownerToChannelMap.get(userId).equals(buyer.getBuyerId()))
                                    .map(Buyer::getManaAmount)
                                    .findFirst()
                                    .orElse(BigDecimal.ZERO))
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
                            .channelId(ownerToChannelMap.get(userId))
                            .manaAmount(content.getBuyers().stream()
                                    .filter(buyer -> ownerToChannelMap.get(userId).equals(buyer.getBuyerId()))
                                    .map(Buyer::getManaAmount)
                                    .findFirst()
                                    .orElse(BigDecimal.ZERO))
                            .build();
                    sendRefundPaymentTransactionBulkOps.insert(SendRefundPaymentTransaction.builder()
                            .transactionId(ObjectId.get().toHexString())
                            .contractFunctionDetails(details)
                            .build());
                }
            }

            if(sendRefundPaymentTransactions) sendRefundPaymentTransactionBulkOps.execute();
            if(sendWatchNowPayLaterRefundPaymentTransactions) sendWatchNowPayLaterRefundPaymentTransactionsBulkOps.execute();
        }

        int buyerCount = content.getBuyers().size() - resolveReportRequest.reporterIDs().size();
        int reportCount = content.getContentReports().size() - resolveReportRequest.reporterIDs().size();
        double reportRate = 0.0;
        if (buyerCount > 0) reportRate = ((double) reportCount / buyerCount) * 100.0;

        Update update = new Update().set("reportRate", reportRate)
                .pull("contentReports", Query.query(Criteria.where("reporterId").in(resolveReportRequest.reporterIDs())));

        Content updatedContent = mongoDBService.findModifyAndReturnNew(query, update, Content.class);
        if (updatedContent == null) throw new SivantisException("Content not found");
        return updatedContent;
    }

    public Content resolveAllReports(ResolveReportRequest resolveReportRequest){
        BulkOperations returnBidsBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, ReturnBidsTransaction.class);
        BulkOperations sendRefundPaymentTransactionBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, SendRefundPaymentTransaction.class);
        BulkOperations sendWatchNowPayLaterRefundPaymentTransactionsBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, SendWatchNowPayLaterRefundPaymentTransactions.class);

        boolean hasReturnBids = false;
        boolean sendRefundPaymentTransactions = false;
        boolean sendWatchNowPayLaterRefundPaymentTransactions = false;

        Query query = new Query(Criteria.where("_id").is(resolveReportRequest.contentID()));
        Content content = mongoDBService.findOptional(query, Content.class).orElseThrow(() -> new SivantisException("Content not found"));

        List<Buyer> buyers = content.getBuyers();
        if(isAuction(content.getContentType())) {
            var setAuctionToNotPurchasableFunctionDetailsList = new ArrayList<ContractFunctionDetails>();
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
            ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(setAuctionToNotPurchasableFunctionDetailsList, ContractFunctionEnum.SetAuctionToNotPurchasable);
            SivantisContractLogs setAuctionToNotPurchasableLog = createServerBatchCallLog(setAuctionToNotPurchasableFunctionDetailsList, contractTransactionReceipt, ContractFunctionEnum.SetAuctionToNotPurchasable);
            mongoDBService.insert(setAuctionToNotPurchasableLog);

        } else {
            if (buyers != null && !buyers.isEmpty()) {
                Set<String> allBuyerIds = buyers.stream()
                        .map(Buyer::getBuyerId)
                        .collect(Collectors.toSet());

                Query watchNowPayLaterQuery = new Query(Criteria.where("contentID").is(content.getContentId())
                        .and("channelId").in(allBuyerIds));
                watchNowPayLaterQuery.fields().include("channelId");
                List<WatchNowPayLater> existingRecords = mongoDBService.find(watchNowPayLaterQuery, WatchNowPayLater.class);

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

        if (hasReturnBids) returnBidsBulkOps.execute();
        if (sendRefundPaymentTransactions) sendRefundPaymentTransactionBulkOps.execute();
        if (sendWatchNowPayLaterRefundPaymentTransactions) sendWatchNowPayLaterRefundPaymentTransactionsBulkOps.execute();

        Update update = new Update()
                .set("reportRate", 0.0)
                .set("contentReports", new ArrayList<>());
        mongoDBService.updateFirst(query, update, Content.class);
        content.setContentReports(new ArrayList<>());
        content.setReportRate(0.0);
        return content;
    }

    public void updateChannelAverageWeeklyViewers(ChannelStreamerInfoRecord channelStreamerInfoRecord) {
        Query query = new Query(Criteria.where("_id").is(channelStreamerInfoRecord.channelId()));
        Update update = new Update().set("streamerInfo", channelStreamerInfoRecord.streamerInfo())
                .set("awvIsUpdated", true);
        mongoDBService.updateFirst(query, update, Channel.class);

        var highestAverageWeeklyViewers = channelService.getHighestAWV(channelStreamerInfoRecord.streamerInfo().stream().map(StreamerInfo::getAverageWeeklyViewers).collect(Collectors.toList()));
        contractServiceInterface.updateAverageWeeklyViewers(channelStreamerInfoRecord.channelId(), highestAverageWeeklyViewers);
    }

    public void approveChannelRequest(ApproveChannelRequest approveChannelRequest) {
        Query query = new Query(Criteria.where("_id").is(approveChannelRequest.getChannelId()));
        query.fields().include("_id").include("channelName").include("ownerId");
        Channel channel = mongoDBService.findOptional(query, Channel.class).orElseThrow(
                () -> new SivantisException("No channel with this id found.")
        );
        var highestAverageWeeklyViewers = channelService.getHighestAWV(approveChannelRequest.getStreamerInfo().stream().map(StreamerInfo::getAverageWeeklyViewers).toList());
        contractServiceInterface.createChannel(
                channel.getChannelId(),
                channel.getChannelName(),
                highestAverageWeeklyViewers,
                channel.getOwnerId()
        );
        Update update = new Update().set("streamerInfo", approveChannelRequest.getStreamerInfo());
        mongoDBService.updateFirst(query, update, Channel.class);
    }

    public void disapproveChannelRequest(DisapproveChannelResponse disapproveChannelResponse){
        if(disapproveChannelResponse.reason().length() > 5000){
            throw new SivantisException("Reason is too large");
        }

        Query query = new Query(Criteria.where("_id").is(disapproveChannelResponse.channelID()));
        query.fields().include("_id").include("ownerId");
        Update update = new Update().set("channelStatus", ChannelStatus.Disapproved)
                .set("nextAvailableResubmitDate", Instant.now().plus(1, ChronoUnit.DAYS));
        Channel channel = mongoDBService.findAndModify(query, update, Channel.class);
        if(channel != null){
            messageService.disapprovedChannelMessage(channel.getChannelId(), channel.getOwnerId(), disapproveChannelResponse.reason());
        }
    }

    public void banUser(String userID, LocalDate unbanDate){
        Query query = new Query(Criteria.where("_id").is(userID));
        Update update = new Update().set("unbanDate", unbanDate)
                .set("isBanned", true);
        mongoDBService.updateFirst(query, update, Users.class);
    }

    public void banChannel(String channelId, LocalDate unbanDate){
        Query query = new Query(Criteria.where("_id").is(channelId));
        Update update = new Update().set("unbanDate", unbanDate)
                .set("isBanned", true);
        mongoDBService.updateFirst(query, update, Users.class);
    }

    public List<AdminDashboardChartInfo> getYearChartData() {
        Instant currentInstant = Instant.now();
        Instant overallStart = currentInstant.minus(12L * 31, ChronoUnit.DAYS);
        List<AdminDashboardChartInfo> chartData = new ArrayList<>();

        Query contractLogQuery = new Query(
                Criteria.where("creationDate").gte(overallStart).lte(currentInstant)
                        .and("contractTransactionReceipt.contractStatusEnum").is(ContractStatusEnum.Completed)
        );
        contractLogQuery.fields().include("creationDate").include("contractTransactionReceipt.gasUsed").include("manaToCompany");
        List<SivantisContractLogs> contractLogs = mongoDBService.find(contractLogQuery, SivantisContractLogs.class);

        for (int i = 0; i < 12; i++) {
            Instant endDate = currentInstant.minus(i * 31, ChronoUnit.DAYS);
            Instant startDate = endDate.minus(31, ChronoUnit.DAYS);

            List<SivantisContractLogs> logsInWindow = contractLogs.stream()
                    .filter(log -> !log.getCreationDate().isBefore(startDate) && !log.getCreationDate().isAfter(endDate))
                    .toList();

            BigDecimal totalManaToCompany = sumIfPositive(logsInWindow, SivantisContractLogs::getManaToCompany);
            BigDecimal totalGasUsed = sumIfPositive(logsInWindow,
                    log -> log.getContractTransactionReceipt() != null
                            ? log.getContractTransactionReceipt().gasUsed()
                            : null);

            var month = endDate.atZone(ZoneOffset.UTC).getMonth().name();
            if(month.length() > 4){
                month = month.substring(0,3);
            }
            chartData.add(new AdminDashboardChartInfo(
                    month, // Use month name as label
                    totalManaToCompany,
                    totalGasUsed
            ));
        }
        Collections.reverse(chartData);
        return chartData;
    }

    public List<AdminDashboardChartInfo> getMonthChartData() {
        Instant currentInstant = Instant.now();
        Instant overallStart = currentInstant.minus(4L * 7, ChronoUnit.DAYS);
        List<AdminDashboardChartInfo> chartData = new ArrayList<>();

        Query contractLogQuery = new Query(
                Criteria.where("creationDate").gte(overallStart).lte(currentInstant)
                        .and("contractTransactionReceipt.contractStatusEnum").is(ContractStatusEnum.Completed)
        );
        contractLogQuery.fields().include("creationDate").include("contractTransactionReceipt.gasUsed").include("manaToCompany");
        List<SivantisContractLogs> contractLogs = mongoDBService.find(contractLogQuery, SivantisContractLogs.class);

        for (int i = 0; i < 5; i++) {
            Instant endDate = currentInstant.minus(i * 7, ChronoUnit.DAYS);
            Instant startDate = endDate.minus(7, ChronoUnit.DAYS);

            List<SivantisContractLogs> logsInWindow = contractLogs.stream()
                    .filter(log -> !log.getCreationDate().isBefore(startDate) && !log.getCreationDate().isAfter(endDate))
                    .toList();

            BigDecimal totalManaToCompany = sumIfPositive(logsInWindow, SivantisContractLogs::getManaToCompany);
            BigDecimal totalGasUsed = sumIfPositive(logsInWindow,
                    log -> log.getContractTransactionReceipt() != null
                            ? log.getContractTransactionReceipt().gasUsed()
                            : null);

            chartData.add(new AdminDashboardChartInfo(
                    endDate.atZone(ZoneOffset.UTC).getMonthValue() + "/" + endDate.atZone(ZoneOffset.UTC).getDayOfMonth(), // Use month name as label
                    totalManaToCompany,
                    totalGasUsed
            ));
        }
        Collections.reverse(chartData);
        return chartData;
    }

    public List<AdminDashboardChartInfo> getWeekChartData() {
        Instant currentInstant = Instant.now();
        Instant overallStart = currentInstant.minus(7, ChronoUnit.DAYS);
        List<AdminDashboardChartInfo> chartData = new ArrayList<>();

        Query contractLogQuery = new Query(
                Criteria.where("creationDate").gte(overallStart).lte(currentInstant)
                        .and("contractTransactionReceipt.contractStatusEnum").is(ContractStatusEnum.Completed)
        );
        contractLogQuery.fields().include("creationDate").include("contractTransactionReceipt.gasUsed").include("manaToCompany");
        List<SivantisContractLogs> contractLogs = mongoDBService.find(contractLogQuery, SivantisContractLogs.class);

        // Get payments for each content with status PendingPurchase or Purchased, grouped by month
        for (int i = 0; i < 8; i++) {
            Instant endDate = currentInstant.minus(i, ChronoUnit.DAYS);
            Instant startDate = endDate.minus(1, ChronoUnit.DAYS);

            List<SivantisContractLogs> logsInWindow = contractLogs.stream()
                    .filter(log -> !log.getCreationDate().isBefore(startDate) && !log.getCreationDate().isAfter(endDate))
                    .toList();

            BigDecimal totalManaToCompany = sumIfPositive(logsInWindow, SivantisContractLogs::getManaToCompany);
            BigDecimal totalGasUsed = sumIfPositive(logsInWindow,
                    log -> log.getContractTransactionReceipt() != null
                            ? log.getContractTransactionReceipt().gasUsed()
                            : null);
            chartData.add(new AdminDashboardChartInfo(
                    endDate.atZone(ZoneOffset.UTC).getMonthValue() + "/" + endDate.atZone(ZoneOffset.UTC).getDayOfMonth(), // Use month name as label
                    totalManaToCompany,
                    totalGasUsed
            ));
        }
        Collections.reverse(chartData);
        return chartData;
    }

    public AdminDashboardToDoRecord getDashboardToDo(){
        Query failedLogsQuery = new Query(Criteria.where("contractTransactionReceipt.contractStatusEnum").is(ContractStatusEnum.Error));
        Long failedLogsCount = mongoDBService.count(failedLogsQuery, SivantisContractLogs.class);

        Query pendingChannelRequest = new Query(Criteria.where("channelStatus").is(ChannelStatus.Pending));
        Long pendingChannelCount = mongoDBService.count(pendingChannelRequest, Channel.class);

        Query reportedContentQuery = new Query(Criteria.where("contentReports.0").exists(true));
        Long reportedContentCount = mongoDBService.count(reportedContentQuery, ContentReport.class);

        return new AdminDashboardToDoRecord(
                failedLogsCount,
                pendingChannelCount,
                reportedContentCount
        );
    }

    public AdminDashboardChangesRecord getDashboardChanges() {
        Instant currentDate = Instant.now();
        Instant monthAgo = currentDate.minus(31, ChronoUnit.DAYS);
        Instant twoMonthsAgo = currentDate.minus(62, ChronoUnit.DAYS);

        Long totalActiveVideos = mongoDBService.count(new Query(Criteria.where("contentEnum").is(ContentEnum.Active)), Content.class);
        Long totalUsers = mongoDBService.count(new Query(Criteria.where("enabled").is(true)), Users.class);
        Long totalActiveChannels = mongoDBService.count(new Query(Criteria.where("channelStatus").is(ChannelStatus.Approved)), Channel.class);
        Long totalTransactions = getTotalCompletedTransactionCount();

        // --- Mana + Transaction Count (same collection, same date range) ---
        Query contractLogQuery = new Query(
                Criteria.where("creationDate").gte(twoMonthsAgo).lte(currentDate)
        );
        contractLogQuery.fields().include("creationDate").include("manaToCompany").include("transactionCount");
        List<SivantisContractLogs> contractLogs = mongoDBService.find(contractLogQuery, SivantisContractLogs.class);

        BigDecimal totalManaThisMonth = contractLogs.stream()
                .filter(log -> log.getManaToCompany() != null
                        && !log.getCreationDate().isBefore(monthAgo) && !log.getCreationDate().isAfter(currentDate))
                .map(SivantisContractLogs::getManaToCompany)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalManaLastMonth = contractLogs.stream()
                .filter(log -> log.getManaToCompany() != null
                        && !log.getCreationDate().isBefore(twoMonthsAgo) && log.getCreationDate().isBefore(monthAgo))
                .map(SivantisContractLogs::getManaToCompany)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal manaPercentageChange = percentageChange(totalManaThisMonth, totalManaLastMonth);

        int totalTransactionsThisMonth = contractLogs.stream()
                .filter(log -> !log.getCreationDate().isBefore(monthAgo) && !log.getCreationDate().isAfter(currentDate))
                .mapToInt(SivantisContractLogs::getTransactionCount)
                .sum();
        int totalTransactionsLastMonth = contractLogs.stream()
                .filter(log -> !log.getCreationDate().isBefore(twoMonthsAgo) && log.getCreationDate().isBefore(monthAgo))
                .mapToInt(SivantisContractLogs::getTransactionCount)
                .sum();
        BigDecimal transactionPercentageChange = percentageChange(
                BigDecimal.valueOf(totalTransactionsThisMonth), BigDecimal.valueOf(totalTransactionsLastMonth));

        // --- Videos ---
        Query contentQuery = new Query(Criteria.where("createdDate").gte(twoMonthsAgo).lte(currentDate));
        contentQuery.fields().include("createdDate").include("_id");
        List<Content> contentList = mongoDBService.find(contentQuery, Content.class);

        long totalVideosThisMonth = contentList.stream()
                .filter(c -> !c.getCreatedDate().isBefore(monthAgo) && !c.getCreatedDate().isAfter(currentDate))
                .count();
        long totalVideosLastMonth = contentList.stream()
                .filter(c -> !c.getCreatedDate().isBefore(twoMonthsAgo) && c.getCreatedDate().isBefore(monthAgo))
                .count();
        BigDecimal videoPercentageChange = percentageChange(
                BigDecimal.valueOf(totalVideosThisMonth), BigDecimal.valueOf(totalVideosLastMonth));

        // --- Users ---
        Query userQuery = new Query(Criteria.where("creationDate").gte(twoMonthsAgo).lte(currentDate));
        userQuery.fields().include("creationDate").include("_id");
        List<Users> users = mongoDBService.find(userQuery, Users.class);

        long totalUsersThisMonth = users.stream()
                .filter(u -> !u.getCreationDate().isBefore(monthAgo) && !u.getCreationDate().isAfter(currentDate))
                .count();
        long totalUsersLastMonth = users.stream()
                .filter(u -> !u.getCreationDate().isBefore(twoMonthsAgo) && u.getCreationDate().isBefore(monthAgo))
                .count();
        BigDecimal userPercentageChange = percentageChange(
                BigDecimal.valueOf(totalUsersThisMonth), BigDecimal.valueOf(totalUsersLastMonth));

        // --- Channels ---
        Query channelQuery = new Query(Criteria.where("approvedDate").gte(twoMonthsAgo).lte(currentDate));
        channelQuery.fields().include("approvedDate").include("_id");
        List<Channel> channels = mongoDBService.find(channelQuery, Channel.class);

        long totalChannelsThisMonth = channels.stream()
                .filter(c -> !c.getApprovedDate().isBefore(monthAgo) && !c.getApprovedDate().isAfter(currentDate))
                .count();
        long totalChannelsLastMonth = channels.stream()
                .filter(c -> !c.getApprovedDate().isBefore(twoMonthsAgo) && c.getApprovedDate().isBefore(monthAgo))
                .count();
        BigDecimal channelPercentageChange = percentageChange(
                BigDecimal.valueOf(totalChannelsThisMonth), BigDecimal.valueOf(totalChannelsLastMonth));

        return new AdminDashboardChangesRecord(
                totalManaThisMonth,
                manaPercentageChange,
                totalVideosThisMonth,
                videoPercentageChange,
                totalActiveVideos,
                totalUsersThisMonth,
                userPercentageChange,
                totalUsers,
                totalChannelsThisMonth,
                channelPercentageChange,
                totalActiveChannels,
                totalTransactionsThisMonth,
                transactionPercentageChange,
                totalTransactions
        );
    }

    public long getTotalCompletedTransactionCount() {
        Aggregation aggregation = Aggregation.newAggregation(
                // 1. Match nested enum field
                Aggregation.match(
                        Criteria.where("contractTransactionReceipt.contractStatusEnum")
                                .is(ContractStatusEnum.Completed)
                ),
                // 2. Group and sum transactionCount
                Aggregation.group().sum("transactionCount").as("totalTransactions")
        );

        AggregationResults<TransactionCountResult> results = mongoDBService.aggregate(
                aggregation,
                SivantisContractLogs.class,
                TransactionCountResult.class
        );

        TransactionCountResult mappedResult = results.getUniqueMappedResult();

        return (mappedResult != null && mappedResult.totalTransactions() != null)
                ? mappedResult.totalTransactions()
                : 0L;
    }

    private BigDecimal percentageChange(BigDecimal current, BigDecimal previous) {
        if (previous.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return current.subtract(previous)
                .divide(previous, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }

    private BigDecimal sumIfPositive(List<SivantisContractLogs> logs, Function<SivantisContractLogs, BigDecimal> extractor) {
        return logs.stream()
                .map(extractor)
                .filter(value -> value != null && value.compareTo(BigDecimal.ZERO) > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean isAuction(String contentType){
        return contentType.equals("Invention") || contentType.equals("Innovation");
    }

    private ContractTransactionReceipt sendServerBatchCallTransaction(List<ContractFunctionDetails> contractFunctionDetails, ContractFunctionEnum contractFunctionEnum){
        return multiSendHelperService.sendServerBatchCallTransaction(contractFunctionDetails, contractFunctionEnum, false);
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
}
