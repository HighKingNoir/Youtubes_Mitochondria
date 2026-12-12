package com.athena.Services;

import com.athena.DTO.ApprovedChannelRecord;
import com.athena.DTO.ChannelNameChangeRecord;
import com.athena.Modal.Blockchain.*;
import com.athena.Modal.Channel.Channel;
import com.athena.Modal.Channel.ChannelStatus;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Content.ContentEnum;
import com.athena.Modal.Job.JobType;
import com.athena.Modal.Job.Jobs;
import com.athena.Modal.Lease.LeaseType;
import com.athena.Modal.User.Users;
import com.athena.Modal.WatchNowPayLater.WatchNowPayLater;
import com.athena.Modal.WatchNowPayLater.WatchNowPayLaterEnum;
import com.mongodb.client.model.changestream.ChangeStreamDocument;
import com.mongodb.client.model.changestream.FullDocument;
import com.mongodb.client.model.changestream.OperationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.BsonDocument;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.web3j.crypto.Credentials;

import java.math.BigInteger;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class JobService {
    private final Web3JService web3jService;
    private final MongoDBService mongoDBService;
    private final MessageService messageService;
    private final GasFeesService gasFeesService;
    private final PaymentService paymentService;
    private final GasLimitService gasLimitService;
    private final SemaphoreService semaphoreService;
    private final CredentialsService credentialsService;
    private final ChangeStreamService changeStreamService;
    private final MultiSendHelperService multiSendHelperService;
    private final ServerSideMultiSendContractService serverSideMultiSendContractService;


    @EventListener(ApplicationReadyEvent.class)
    public void startWatcher() {

        changeStreamService.watch(
                LeaseType.Jobs,
                mongoDBService.getCollectionName(Jobs.class),
                FullDocument.UPDATE_LOOKUP,
                this::handleJobs,
                this::jobsCatchUp
        );
    }

    private void jobsCatchUp() {
        List<Jobs> allJobs = mongoDBService.findAll(Jobs.class);
        for (Jobs job: allJobs){
            switch(job.getJobType()){
                case ClientSideMultiCall -> handleClientSideMultiCallCatchUp();
                case AverageWeeklyViewersUpdate -> handleAverageWeeklyViewersUpdate();
                case WatchNowPayLaterPayment -> handleWatchNowPayLaterPayment();
                case SendWeeklyMana -> handleSendWeeklyMana();
                case DailyCheckup -> handleDailyCheckupCatchup();
            }
            mongoDBService.delete(job);
        }
    }

    private void handleJobs(ChangeStreamDocument<Document> event) {
        OperationType opType = event.getOperationType();
        if (opType == null) {
            return;
        }
        if (opType.equals(OperationType.INSERT)) {
            if (event.getDocumentKey() == null) {
                return;
            }
            BsonDocument documentKey = event.getDocumentKey();

            String id = documentKey.getString("_id").getValue();
            JobType jobType = JobType.valueOf(id);
            switch(jobType){
                case ClientSideMultiCall -> handleClientSideMultiCall();
                case WatchNowPayLaterPayment -> handleWatchNowPayLaterPayment();
                case AverageWeeklyViewersUpdate -> handleAverageWeeklyViewersUpdate();
                case SendWeeklyMana -> handleSendWeeklyMana();
                case DailyCheckup -> handleDailyCheckup();
            }
            mongoDBService.deleteById(id, Jobs.class);
        }
    }

    private void handleAverageWeeklyViewersUpdate() {
        int batchSize = 250;
        while (true){
            Query query = Query.query(
                    new Criteria().andOperator(
                            Criteria.where("channelStatus").is(ChannelStatus.Approved),
                            Criteria.where("awvIsUpdated").is(true)
                    )
            ).limit(batchSize);
            query.fields().include("_id");
            List<String> batch = mongoDBService.find(query, Channel.class).stream().map(Channel::getChannelId).toList();
            if(batch.isEmpty()){
                break;
            }

            mongoDBService.updateMulti(
                    Query.query(Criteria.where("_id").in(batch)),
                    new Update().set("awvIsUpdated", false),
                    Channel.class
            );
        }
    }


    private void handleClientSideMultiCallCatchUp() {
        handleInProgressMultiCall();
        handleClientSideMultiCall();
    }

    private void handleInProgressMultiCall() {
        while (true){
            Query query = new Query(Criteria.where("status").is(BlockchainInteractionStatusEnum.InProgress)).limit(100);
            var clientSideMultiCallPackages = mongoDBService.find(query, ClientSideMultiCallPackage.class);
            if(clientSideMultiCallPackages.isEmpty()){
                break;
            }
            processClientSideMultiCall(clientSideMultiCallPackages, false);
        }
    }

    private void handleClientSideMultiCall() {
        while (true){
            Query query = new Query(Criteria.where("status").is(BlockchainInteractionStatusEnum.Awaiting)).limit(62);
            var clientSideMultiCallPackages = mongoDBService.find(query, ClientSideMultiCallPackage.class);
            if(clientSideMultiCallPackages.isEmpty()){
                break;
            }
            processClientSideMultiCall(clientSideMultiCallPackages, true);
        }
    }

    private void processClientSideMultiCall(List<ClientSideMultiCallPackage> clientSideMultiCallPackages, Boolean isAwaiting){
        List<String> packageIds = clientSideMultiCallPackages.stream().map(ClientSideMultiCallPackage::getPackageId).toList();
        Query packageQuery = new Query(Criteria.where("packageId").in(packageIds));
        if (isAwaiting){
            Update inProgressUpdate = new Update().set("status", BlockchainInteractionStatusEnum.InProgress);
            mongoDBService.findAndModify(packageQuery, inProgressUpdate, ClientSideMultiCallPackage.class);
        }

        Credentials credentials = credentialsService.getCredentials();
        ArrayList<MultiCallResponse> multiCallResponses = new ArrayList<>();
        var estimatedGasLimit = multiSendHelperService.baseGas;
        List<byte[]> transactions = new ArrayList<>();
        var transactionCount = 0;
        for (int index = 0; index < clientSideMultiCallPackages.size(); index++) {
            var clientSideMultiCallPackage = clientSideMultiCallPackages.get(index);
            if(estimatedGasLimit.add(getGasLimit(clientSideMultiCallPackage.getContractFunctionDetails().contractFunctionEnum())).compareTo(multiSendHelperService.GAS_LIMIT) > 0){
                var contractTransactionReceipt = multiSendHelperService.executeMultiCall(
                        credentials,
                        gasFeesService.getGasFees(web3jService.web3j),
                        estimatedGasLimit,
                        transactions
                );
                credentials = credentialsService.getCredentials();
                var multiCallResponse = MultiCallResponse.builder()
                        .contractTransactionReceipt(contractTransactionReceipt)
                        .transactionCount(transactionCount)
                        .build();
                multiCallResponses.add(multiCallResponse);
                estimatedGasLimit = multiSendHelperService.baseGas;
                transactions = new ArrayList<>();
                transactionCount = 0;
            }
            estimatedGasLimit = estimatedGasLimit.add(getGasLimit(clientSideMultiCallPackage.getContractFunctionDetails().contractFunctionEnum()));
            transactions.add(clientSideMultiCallPackage.getFunctionData());
            transactionCount++;
            if (index == clientSideMultiCallPackages.size() - 1){
                var contractTransactionReceipt = multiSendHelperService.executeMultiCall(
                        credentials,
                        gasFeesService.getGasFees(web3jService.web3j),
                        estimatedGasLimit,
                        transactions
                );
                var multiCallResponse = MultiCallResponse.builder()
                        .contractTransactionReceipt(contractTransactionReceipt)
                        .transactionCount(transactionCount)
                        .build();
                multiCallResponses.add(multiCallResponse);
            }
        }
        int index = 0;
        BulkOperations sivantisContractLogsBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, SivantisContractLogs.class);
        for (MultiCallResponse multiCallResponse: multiCallResponses){
            List<ClientSideMultiCallPackage> subList = clientSideMultiCallPackages.subList(
                    index,
                    index + multiCallResponse.transactionCount()
            );
            var clientMultiCallLog = createMultiCallLog(subList, multiCallResponse.transactionCount());
            clientMultiCallLog.setContractTransactionReceipt(multiCallResponse.contractTransactionReceipt());
            if(multiCallResponse.contractTransactionReceipt().contractStatusEnum().equals(ContractStatusEnum.Completed)){
                functionChecks(subList, multiCallResponse.contractTransactionReceipt().transactionHash());
            }
            sivantisContractLogsBulkOps.insert(clientMultiCallLog);
            index += multiCallResponse.transactionCount();
        }
        mongoDBService.remove(packageQuery, ClientSideMultiCallPackage.class);
        sivantisContractLogsBulkOps.execute();
    }

    private BigInteger getGasLimit(ContractFunctionEnum contractFunctionEnum){
        return gasLimitService.getGasLimit(contractFunctionEnum, 1);
    }

    private void handleDailyCheckupCatchup() {
        List<Content> batch = mongoDBService.find(
                Query.query(Criteria.where("dailyCheckupStatus").is(BlockchainInteractionStatusEnum.InProgress)),
                Content.class
        );
        if (batch.isEmpty()) {
            return;
        }

        processDailyCheckupBatch(batch);
    }

    public void handleDailyCheckup() {
        int batchSize = 100;

        Instant fourDaysAgo = Instant.now().minus(4, ChronoUnit.DAYS);

        Instant startOfToday = LocalDate.now()
                .atStartOfDay()
                .toInstant(ZoneOffset.UTC);

        while (true) {
            List<Content> batch = mongoDBService.find(
                    Query.query(
                            Criteria.where("contentEnum").in(Arrays.asList(ContentEnum.Active, ContentEnum.InProgress))
                                    .and("dailyCheckupStatus").is(BlockchainInteractionStatusEnum.Awaiting)
                                    .and("lastDailyCheckAt").lt(startOfToday)
                                    .and("releaseDate").gte(fourDaysAgo)
                    ).limit(batchSize),
                    Content.class
            );

            if (batch.isEmpty()) {
                break;
            }

            processDailyCheckupBatch(batch);
        }
    }

    private void handleSendWeeklyMana() {
        int batchSize = multiSendHelperService.GAS_LIMIT.subtract(multiSendHelperService.baseGas).divide(
                getGasLimit(ContractFunctionEnum.SendWeeklyMana)).intValue();
        Instant startOfWeek = LocalDate.now()
                .with(DayOfWeek.MONDAY)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();
        while (true){
            Query query = Query.query(
                    new Criteria().andOperator(
                            Criteria.where("isContentCreator").is(true),
                            Criteria.where("lastWeeklyManaSentAt").lt(startOfWeek)
                    )
            ).limit(batchSize);
            query.fields().include("_id");
            List<String> batch = mongoDBService.find(query, Users.class).stream().map(Users::getUserId).toList();
            if(batch.isEmpty()){
                break;
            }
            serverSideMultiSendContractService.sendWeeklyManaMultiCall(batch);
            mongoDBService.updateMulti(
                    Query.query(Criteria.where("_id").in(batch)),
                    new Update().set("lastWeeklyManaSentAt", Instant.now()),
                    Users.class
            );
        }
    }

    private void handleWatchNowPayLaterPayment() {
        int batchSize = multiSendHelperService.GAS_LIMIT.subtract(multiSendHelperService.baseGas).divide(
                getGasLimit(ContractFunctionEnum.WatchNowPayLaterPayment)).intValue();
        Instant now = Instant.now();
        while (true){
            List<WatchNowPayLater> batch = mongoDBService.find(
                    Query.query(
                            new Criteria().andOperator(
                                    Criteria.where("watchNowPayLaterEnum").is(WatchNowPayLaterEnum.Unpaid),
                                    Criteria.where("nextPaymentDate").lt(now)
                            )
                    ).limit(batchSize),
                    WatchNowPayLater.class
            );
            if(batch.isEmpty()){
                break;
            }
            serverSideMultiSendContractService.watchNowPayLaterPaymentsMultiCall(batch);
        }
    }

    private void processDailyCheckupBatch(List<Content> batch){
        LocalDate currentDate = LocalDate.now();
        List<Content> returnAllManaContent = new ArrayList<>();
        List<Content> messageWarningContent = new ArrayList<>();
        List<Content> successfulVideoContent = new ArrayList<>();
        List<Content> releaseEmailsContent = new ArrayList<>();
        List<Content> failedToSendEmailsContent = new ArrayList<>();
        for(Content content: batch) {
            var releaseDate = content.getReleaseDate();
            if (content.getIsComplete()) {
                if (releaseDate.isEqual(currentDate.plusDays(1))) {
                    releaseEmailsContent.add(content);
                }
                else if (releaseDate.isEqual(currentDate.minusDays(1)) &&  !content.getSentEmails()) {
                    failedToSendEmailsContent.add(content);
                }
                else if (releaseDate.isEqual(currentDate.minusDays(2))) {
                    successfulVideoContent.add(content);
                }
            }
            else {
                if (releaseDate.isEqual(currentDate.minusDays(4))) {
                    messageWarningContent.add(content);
                }
                if (releaseDate.isEqual(currentDate.minusDays(2))) {
                    returnAllManaContent.add(content);
                }
            }
        }

        List<Runnable> tasks = new ArrayList<>();
        if(!returnAllManaContent.isEmpty() || !failedToSendEmailsContent.isEmpty()){
            List<Content> allContentNeedingReturn = new ArrayList<>(returnAllManaContent);
            if(!failedToSendEmailsContent.isEmpty()) allContentNeedingReturn.addAll(failedToSendEmailsContent);

            tasks.add(() -> {
                serverSideMultiSendContractService.returnAllManaMultiCall(allContentNeedingReturn);
                messageService.failedVideoMessage(returnAllManaContent, failedToSendEmailsContent);
            });
        }
        if(!messageWarningContent.isEmpty()) tasks.add(() -> messageService.warningMessage(messageWarningContent));
        if(!successfulVideoContent.isEmpty()) tasks.add(() -> serverSideMultiSendContractService.successfulVideoMultiCall(successfulVideoContent));
        if(!releaseEmailsContent.isEmpty()) tasks.add(() -> serverSideMultiSendContractService.releaseEmailsMultiCall(releaseEmailsContent));

        semaphoreService.runSharedBatch(tasks);
        mongoDBService.updateMulti(
                new Query(Criteria.where("_id").in(batch.stream().map(Content::getContentId).toList())),
                new Update()
                        .set("dailyCheckupStatus", BlockchainInteractionStatusEnum.Awaiting)
                        .set("lastDailyCheckAt", Instant.now()),
                Content.class
        );
    }

    private SivantisContractLogs createMultiCallLog(List<ClientSideMultiCallPackage> clientSideMultiCallPackages, Integer transactionCount){
        var contractFunctionDetails = clientSideMultiCallPackages.stream().map(ClientSideMultiCallPackage::getContractFunctionDetails).toList();
        return SivantisContractLogs.builder()
                .logId(ObjectId.get().toHexString())
                .creationDate(Instant.now())
                .contractEnum(ContractEnum.ClientMultiCall)
                .contractFunctionDetails(contractFunctionDetails)
                .transactionCount(transactionCount)
                .build();
    }


    private void functionChecks(
            List<ClientSideMultiCallPackage> clientSideMultiCallPackages,
            String transactionHash
    ) {
        BulkOperations contentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Content.class);
        BulkOperations userBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Users.class);

        boolean hasContentBulkOps = false;
        boolean hasUserBulkOps = false;

        List<ChannelNameChangeRecord> channelNameChangeRecords = new ArrayList<>();
        List<ApprovedChannelRecord> approvedChannelRecords = new ArrayList<>();

        Instant startOfLastWeek = LocalDate.now()
                .with(DayOfWeek.MONDAY)
                .minusWeeks(1)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        for (ClientSideMultiCallPackage pkg : clientSideMultiCallPackages) {
            var details = pkg.getContractFunctionDetails();
            switch (details.contractFunctionEnum()) {
                case AddChannel ->
                        approvedChannelRecords.add(new ApprovedChannelRecord(
                                details.channelId(),
                                details.channelOwnerId(),
                                transactionHash
                        ));

                case ReactivateAuction, CreateNewAuction ->{
                    Query query = new Query(Criteria.where("_id").is(details.contentID()));
                    Update update = new Update().set("contentEnum", ContentEnum.Active)
                            .set("activeDate", Instant.now());
                    contentBulkOps.updateOne(query, update);
                    hasContentBulkOps = true;
                }
                case AddContentCreator ->{
                    Query userQuery = new Query(Criteria.where("_id").is(details.userID()));
                    Update userUpdate = new Update()
                            .set("isContentCreator", true)
                            .set("lastWeeklyManaSentAt", startOfLastWeek)
                            .set("contentCreatorPending", false);
                    userBulkOps.updateOne(userQuery, userUpdate);
                    hasUserBulkOps = true;
                    Query query = new Query(Criteria.where("creatorId").is(details.userID())
                            .and("pendingCreatorApproval").is(true));
                    Update update = new Update().set("activeDate", Instant.now())
                            .set("pendingCreatorApproval", false)
                            .set("contentEnum", ContentEnum.Active);
                    contentBulkOps.updateMulti(query, update);
                    hasContentBulkOps = true;
                }
                case ChangeChannelName -> channelNameChangeRecords.add(new ChannelNameChangeRecord(
                        details.channelId(),
                        details.channelOwnerId()
                ));
            }
        }

        if (hasUserBulkOps) userBulkOps.execute();
        if (hasContentBulkOps) contentBulkOps.execute();
        if (!approvedChannelRecords.isEmpty()) messageService.approvedChannelMessage(approvedChannelRecords);
        if (!channelNameChangeRecords.isEmpty()) messageService.successfulChannelNameChange(channelNameChangeRecords, transactionHash);
    }

}
