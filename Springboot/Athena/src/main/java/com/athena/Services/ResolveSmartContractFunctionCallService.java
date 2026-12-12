package com.athena.Services;


import com.athena.DTO.*;
import com.athena.Exception.SivantisException;
import com.athena.Modal.Blockchain.*;
import com.athena.Modal.Channel.Channel;
import com.athena.Modal.Channel.StreamerInfo;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Content.ContentEnum;
import com.athena.Modal.User.Users;
import com.athena.Modal.WatchNowPayLater.WatchNowPayLater;
import com.athena.Modal.WatchNowPayLater.WatchNowPayLaterEnum;
import com.athena.SmartContracts.InterfaceService.InterfaceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.web3j.abi.datatypes.Address;
import org.web3j.abi.datatypes.Function;
import org.web3j.abi.datatypes.Utf8String;
import org.web3j.abi.datatypes.generated.Uint256;
import org.web3j.abi.datatypes.generated.Uint8;
import org.web3j.crypto.Credentials;
import org.web3j.crypto.RawTransaction;
import org.web3j.crypto.TransactionEncoder;
import org.web3j.protocol.core.RemoteFunctionCall;
import org.web3j.protocol.core.methods.response.EthSendTransaction;
import org.web3j.protocol.core.methods.response.TransactionReceipt;
import org.web3j.protocol.exceptions.TransactionException;
import org.web3j.tx.gas.StaticGasProvider;
import org.web3j.tx.response.PollingTransactionReceiptProcessor;
import org.web3j.utils.Numeric;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class ResolveSmartContractFunctionCallService {

    private final Web3JService web3JService;
    private final NonceService nonceService;
    private final ChannelService channelService;
    private final MongoDBService mongoDBService;
    private final MessageService messageService;
    private final PaymentService paymentService;
    private final GasFeesService gasFeesService;
    private final GasLimitService gasLimitService;
    private final CredentialsService credentialsService;
    private final MultiSendHelperService multiSendHelperService;

    private final Semaphore globalSemaphore = new Semaphore(6);

    @Value("${contract.interface.address}")
    private String interfaceModuleAddress;

    @Value("${spring.profiles.active:dev}")
    private String environment;

    public void resolveBatchCall(String logId){
        Query query = new Query(Criteria.where("_id").is(logId));
        var log = mongoDBService.findOptional(query, SivantisContractLogs.class).orElseThrow(
                () -> new SivantisException("Log not found")
        );
        if(!log.getContractEnum().equals(ContractEnum.ServerBatchCall)){
            throw new SivantisException("Invalid Contract Enum");
        }
        if(!log.getContractTransactionReceipt().contractStatusEnum().equals(ContractStatusEnum.Error)){
            throw new SivantisException("Log must have an error");
        }
        switch (log.getContractFunctionDetails().getFirst().contractFunctionEnum()){
            case SendMana -> resolveSendManaMultiCall(log);
            case ReturnBids -> resolveReturnBidsBatchCall(log);
            case SendWeeklyMana, SetAuctionToNotPurchasable, IncreaseCreatorRank, UpdateAverageWeeklyViewers,
                 UpdatePersonalWallet -> resolveLog(log);
            case SendRefundPayment -> resolveSendRefundPaymentMultiCall(log);
            case SendWatchNowPayLaterRefundPayment -> resolveSendWatchNowPayLaterRefundPaymentMultiCall(log);
            case WatchNowPayLaterPayment -> resolveWatchNowPayLaterPaymentMultiCall(log);
            case PayForContent ->  resolvePayForContentBatchCall(log);
            case WatchNowPayLater -> resolveWatchNowPayLaterBatchCall(log);
            default -> throw new SivantisException("Invalid Contract Function Enum");
        }
    }
    
    private void resolveLog(SivantisContractLogs unresolvedLog){
        ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(unresolvedLog.getContractFunctionDetails(), unresolvedLog.getBatchContractFunctionEnum());
        unresolvedLog.setContractTransactionReceipt(contractTransactionReceipt);
        if(contractTransactionReceipt.contractStatusEnum().equals(ContractStatusEnum.Error)){
            throw new SivantisException("Unable to Resolve Log");
        }
        mongoDBService.save(unresolvedLog);
    }


    private void resolveWatchNowPayLaterBatchCall(SivantisContractLogs unresolvedLog) {
        resolveLog(unresolvedLog);

        List<ChannelPurchaseRecord> channelPurchaseRecords =  new ArrayList<>();
        for (ContractFunctionDetails details : unresolvedLog.getContractFunctionDetails()) {
            channelPurchaseRecords.add(new ChannelPurchaseRecord(
                    details.channelId(),
                    details.contentID(),
                    details.channelOwnerId()
            ));
        }

        messageService.purchasedPaymentChannelMessage(channelPurchaseRecords, unresolvedLog.getContractTransactionReceipt().transactionHash());
    }

    private void resolvePayForContentBatchCall(SivantisContractLogs unresolvedLog) {
        resolveLog(unresolvedLog);

        List<ChannelPurchaseRecord> channelPurchaseRecords =  new ArrayList<>();
        for (ContractFunctionDetails details : unresolvedLog.getContractFunctionDetails()) {
            channelPurchaseRecords.add(new ChannelPurchaseRecord(
                    details.channelId(),
                    details.contentID(),
                    details.channelOwnerId()
            ));
        }

        messageService.purchasedPaymentChannelMessage(channelPurchaseRecords, unresolvedLog.getContractTransactionReceipt().transactionHash());
    }

    public void resolveMultiCall(String logId){
        Query query = new Query(Criteria.where("_id").is(logId));
        var log = mongoDBService.findOptional(query, SivantisContractLogs.class).orElseThrow(
                () -> new SivantisException("Log not found")
        );
        if(!log.getContractTransactionReceipt().contractStatusEnum().equals(ContractStatusEnum.Error)){
            throw new SivantisException("Log must have an error");
        }
        if(!log.getContractEnum().equals(ContractEnum.ClientMultiCall)){
            throw new SivantisException("Invalid Contract Enum");
        }
        resolveClientMultiCall(log);
    }

    public void splitMultiCall(String logId){
        Query query = new Query(Criteria.where("_id").is(logId));
        var multiCallLog = mongoDBService.findOptional(query, SivantisContractLogs.class).orElseThrow(
                () -> new SivantisException("Log not found")
        );
        if(!multiCallLog.getContractEnum().equals(ContractEnum.ClientMultiCall)){
            throw new SivantisException("Invalid Contract Enum");
        }
        if(!multiCallLog.getContractTransactionReceipt().contractStatusEnum().equals(ContractStatusEnum.Error)){
            throw new SivantisException("Log must have an error");
        }
        for (ContractFunctionDetails contractFunctionDetails: multiCallLog.getContractFunctionDetails()){
            switch (contractFunctionDetails.contractFunctionEnum()){
                case AddContentCreator -> {
                    var warChestLog = createWarChestServiceLogs(contractFunctionDetails);
                    resolveFunction(warChestLog);
                }
                case CreateNewAuction, ReactivateAuction -> {
                    var bidLog = createBidServiceLogs(contractFunctionDetails);
                    resolveFunction(bidLog);
                }
                case AddChannel, ChangeChannelName -> {
                    var channelLog = createChannelServiceLogs(contractFunctionDetails);
                    resolveFunction(channelLog);
                }
            }
        }
        mongoDBService.delete(multiCallLog);
    }

    public void resolveSingleFunctionContactLog(String logId)  {
        Query query = new Query(Criteria.where("_id").is(logId));
        var log = mongoDBService.findOptional(query, SivantisContractLogs.class).orElseThrow(
                () -> new SivantisException("Log not found")
        );
        if(log.getContractEnum().equals(ContractEnum.ClientMultiCall)){
            throw new SivantisException("Invalid Contract Enum");
        }
        if(!log.getContractTransactionReceipt().contractStatusEnum().equals(ContractStatusEnum.Error)){
            throw new SivantisException("Log must have an error");
        }
        if (log.getContractFunctionDetails().size() > 1) throw new SivantisException("Log has more than one contract function");
        resolveFunction(log);
    }

    public void resolveOnChain(String logID) {
        Query query = new Query(Criteria.where("_id").is(logID));
        Update update = new Update().set("contractTransactionReceipt.contractStatusEnum", ContractStatusEnum.Completed);
        mongoDBService.updateFirst(query, update, SivantisContractLogs.class);
    }

    private void resolveFunction(SivantisContractLogs log){
        switch (log.getContractFunctionDetails().getFirst().contractFunctionEnum()){
            case CreateNewAuction -> resolveCreateNewAuction(log);
            case ReactivateAuction -> resolveReactivateAuction(log);
            case AddChannel -> resolveAddChannel(log);
            case ChangeChannelName -> resolveChangeChannelName(log);
            case AddContentCreator -> resolveAddContentCreator(log);
            default -> throw new SivantisException("Invalid Contract Function Enum");
        }
    }

    private void resolveAddContentCreator(SivantisContractLogs log) {
        String userId = log.getContractFunctionDetails().getFirst().userID();
        Query userQuery = new Query(Criteria.where("_id").is(userId));
        userQuery.fields().include("_id").include("personalWallet").include("rank");
        Users user = mongoDBService.findOptional(userQuery, Users.class).orElseThrow(
                () -> new SivantisException("User Not Found")
        );
        var credentials = credentialsService.getCredentials();
        var gasFees = gasFeesService.getGasFees(web3JService.web3j);
        var gasLimit = getGasLimit(ContractFunctionEnum.AddContentCreator);
        var functionCall = loadInterfaceService(credentials, gasFees, gasLimit).addContentCreator(user.getUserId(), user.getPersonalWallet(), BigInteger.valueOf(user.getRank()));
        ContractTransactionReceipt receipt = executeFunctionCall(functionCall, credentials, gasFees, gasLimit);
        if (receipt.contractStatusEnum().equals(ContractStatusEnum.BlackOps)) {
            log.setContractTransactionReceipt(receipt);
            mongoDBService.save(log);
            return;
        }
        log.setContractTransactionReceipt(receipt);
        Instant startOfLastWeek = LocalDate.now()
                .with(DayOfWeek.MONDAY)
                .minusWeeks(1)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();
        Update userUpdate = new Update()
                .set("isContentCreator", true)
                .set("lastWeeklyManaSentAt", startOfLastWeek)
                .set("contentCreatorPending", false);
        mongoDBService.updateFirst(userQuery, userUpdate, Users.class);
        Query query = new Query(Criteria.where("creatorId").is(userId)
                .and("pendingCreatorApproval").is(true));
        Update update = new Update().set("activeDate", Instant.now())
                .set("pendingCreatorApproval", false)
                .set("contentEnum", ContentEnum.Active);
        mongoDBService.updateMulti(query, update, Content.class);
        mongoDBService.save(log);

    }

    private void resolveChangeChannelName(SivantisContractLogs log) {
        String channelId = log.getContractFunctionDetails().getFirst().channelId();
        Query query =  new Query(Criteria.where("_id").is(channelId));
        query.fields().include("_id").include("scheduledChannelName");
        Channel channel = mongoDBService.findOptional(query, Channel.class).orElseThrow(
                () -> new SivantisException("Channel Not Found")
        );
        var credentials = credentialsService.getCredentials();
        var gasFees = gasFeesService.getGasFees(web3JService.web3j);
        var gasLimit = getGasLimit(ContractFunctionEnum.ChangeChannelName);
        var functionCall = loadInterfaceService(credentials, gasFees, gasLimit).changeChannelName(channel.getChannelId(), channel.getScheduledChannelName());
        ContractTransactionReceipt receipt = executeFunctionCall(functionCall, credentials, gasFees, gasLimit);
        if (receipt.contractStatusEnum().equals(ContractStatusEnum.BlackOps)) {
            log.setContractTransactionReceipt(receipt);
            mongoDBService.save(log);
            return;
        }
        ChannelNameChangeRecord channelNameChangeRecord = new ChannelNameChangeRecord(
                channelId,
                log.getContractFunctionDetails().getFirst().channelOwnerId()
        );
        messageService.successfulChannelNameChange(List.of(channelNameChangeRecord), receipt.transactionHash());
        log.setContractTransactionReceipt(receipt);
        mongoDBService.save(log);
    }
    
    private void resolveAddChannel(SivantisContractLogs log) {
        String channelId = log.getContractFunctionDetails().getFirst().channelId();
        Query query =  new Query(Criteria.where("_id").is(channelId));
        query.fields().include("_id").include("streamerInfo");
        Channel channel = mongoDBService.findOptional(query, Channel.class).orElseThrow(
                () -> new SivantisException("Channel not found")
        );
        var highestAverageWeeklyViewers = channelService.getHighestAWV(channel.getStreamerInfo().stream().map(StreamerInfo::getAverageWeeklyViewers).collect(Collectors.toList()));
        var credentials = credentialsService.getCredentials();
        var gasFees = gasFeesService.getGasFees(web3JService.web3j);
        var gasLimit = getGasLimit(ContractFunctionEnum.AddChannel);
        var functionCall = loadInterfaceService(credentials, gasFees, gasLimit).addChannel(channel.getChannelId(), channel.getChannelName(), BigInteger.valueOf(Math.round(highestAverageWeeklyViewers)));
        ContractTransactionReceipt receipt = executeFunctionCall(functionCall, credentials, gasFees, gasLimit);
        if (receipt.contractStatusEnum().equals(ContractStatusEnum.BlackOps)) {
            log.setContractTransactionReceipt(receipt);
            mongoDBService.save(log);
            return;
        }
        log.setContractTransactionReceipt(receipt);
        ApprovedChannelRecord addChannelApprovedRecord = new ApprovedChannelRecord(
                channelId,
                log.getContractFunctionDetails().getFirst().channelOwnerId(),
                receipt.transactionHash()
        );
        messageService.approvedChannelMessage(List.of(addChannelApprovedRecord));
        mongoDBService.save(log);
    }

    private void resolveReactivateAuction(SivantisContractLogs log) {
        Query contentQuery = new Query(Criteria.where("_id").is(log.getContractFunctionDetails().getFirst().contentID()));
        contentQuery.fields().include("_id").include("numbBidders").include("startingCost");
        Content content = mongoDBService.findOptional(contentQuery, Content.class).orElseThrow(
                () -> new SivantisException("Content not found")
        );
        Query userQuery = new Query(Criteria.where("_id").is(log.getContractFunctionDetails().getFirst().userID()));
        userQuery.fields().include("_id").include("personalWallet");
        Users user = mongoDBService.findOptional(userQuery, Users.class).orElseThrow(
                () -> new SivantisException("User not found")
        );
        var credentials = credentialsService.getCredentials();
        var gasFees = gasFeesService.getGasFees(web3JService.web3j);
        var gasLimit = getGasLimit(ContractFunctionEnum.ReactivateAuction);
        var functionCall = loadInterfaceService(credentials, gasFees, gasLimit)
                .reactivateAuction(
                        content.getContentId(),
                        BigInteger.valueOf(content.getNumbBidders()),
                        BigInteger.valueOf(content.getStartingCost()),
                        user.getPersonalWallet()
                );
        ContractTransactionReceipt receipt = executeFunctionCall(functionCall, credentials, gasFees, gasLimit);
        if (receipt.contractStatusEnum().equals(ContractStatusEnum.BlackOps)) {
            log.setContractTransactionReceipt(receipt);
            mongoDBService.save(log);
            return;
        }
        log.setContractTransactionReceipt(receipt);
        Update update = new Update().set("contentEnum", ContentEnum.Active)
                .set("activeDate", Instant.now());
        mongoDBService.updateFirst(contentQuery, update, Content.class);
        mongoDBService.save(log);
    }

    private void resolveCreateNewAuction(SivantisContractLogs log) {
        Query contentQuery = new Query(Criteria.where("_id").is(log.getContractFunctionDetails().getFirst().contentID()));
        contentQuery.fields().include("_id").include("numbBidders").include("startingCost");
        Content content = mongoDBService.findOptional(contentQuery, Content.class).orElseThrow(
                () -> new SivantisException("Content not found")
        );
        Query userQuery = new Query(Criteria.where("_id").is(log.getContractFunctionDetails().getFirst().userID()));
        userQuery.fields().include("_id").include("personalWallet");
        Users user = mongoDBService.findOptional(userQuery, Users.class).orElseThrow(
                () -> new SivantisException("User not found")
        );
        var credentials = credentialsService.getCredentials();
        var gasFees = gasFeesService.getGasFees(web3JService.web3j);
        var gasLimit = getGasLimit(ContractFunctionEnum.CreateNewAuction);
        var functionCall = loadInterfaceService(credentials, gasFees,gasLimit).createNewAuction(content.getContentId(), BigInteger.valueOf(content.getNumbBidders()), BigInteger.valueOf(content.getStartingCost()), user.getPersonalWallet());
        ContractTransactionReceipt receipt = executeFunctionCall(functionCall, credentials, gasFees, gasLimit);
        if (receipt.contractStatusEnum().equals(ContractStatusEnum.BlackOps)) {
            log.setContractTransactionReceipt(receipt);
            mongoDBService.save(log);
            return;
        }
        log.setContractTransactionReceipt(receipt);
        Update update = new Update().set("contentEnum", ContentEnum.Active)
                .set("activeDate", Instant.now());
        mongoDBService.updateFirst(contentQuery, update, Content.class);
        mongoDBService.save(log);

    }

    private void resolveSendWatchNowPayLaterRefundPaymentMultiCall(SivantisContractLogs unresolvedLog) {
        resolveLog(unresolvedLog);

        List<ReturnManaRecord> returnManaRecords = getReturnManaRecords(unresolvedLog.getContractFunctionDetails());
        paymentService.refundPurchasedContent(returnManaRecords, unresolvedLog.getContractTransactionReceipt().transactionHash());
    }

    private void resolveClientMultiCall(SivantisContractLogs unresolvedLog) {
        List<ClientSideMultiCallPackage> clientSideMultiCallPackage = repackageClientMultiCall(unresolvedLog);
        org.web3j.crypto.Credentials credentials = credentialsService.getCredentials();
        List<byte[]> transactions = new ArrayList<>();
        for(ClientSideMultiCallPackage multiCallPackage: clientSideMultiCallPackage){
            transactions.add(multiCallPackage.getFunctionData());
        }
        var contractTransactionReceipt = multiSendHelperService.executeMultiCall(
                credentials,
                gasFeesService.getGasFees(web3JService.web3j),
                BigInteger.valueOf(13000000L),
                transactions
        );
        if(contractTransactionReceipt.contractStatusEnum().equals(ContractStatusEnum.Error)){
            throw new SivantisException("Unable to Resolve Log");
        }
        unresolvedLog.setContractTransactionReceipt(contractTransactionReceipt);
        functionChecks(clientSideMultiCallPackage, contractTransactionReceipt.transactionHash());
        mongoDBService.save(unresolvedLog);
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
    

    private void resolveWatchNowPayLaterPaymentMultiCall(SivantisContractLogs unresolvedLog){
        resolveLog(unresolvedLog);

        BulkOperations bulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, WatchNowPayLater.class);
        List<Criteria> pairCriteria = unresolvedLog.getContractFunctionDetails().stream()
                .map(d -> Criteria.where("contentID").is(d.contentID()).and("channelId").is(d.channelId()))
                .toList();

        Query watchNowPayLaterQuery = new Query(
                new Criteria().orOperator(pairCriteria.toArray(new Criteria[0]))
        );
        watchNowPayLaterQuery.fields().include("_id").include("paymentsLeft");
        List<WatchNowPayLater> watchNowPayLaterList = mongoDBService.find(watchNowPayLaterQuery, WatchNowPayLater.class);

        for (WatchNowPayLater watchNowPayLater: watchNowPayLaterList){
            var paymentsLeft = watchNowPayLater.getPaymentsLeft() - 1;
            Query query = new Query(Criteria.where("_id").is(watchNowPayLater.getWatchNowPlayLaterId()));
            Update update = new Update().set("paymentsLeft", paymentsLeft);
            if(paymentsLeft == 0){
                update.set("watchNowPayLaterEnum", WatchNowPayLaterEnum.Paid);
            } else {
                update.set("nextPaymentDate", Instant.now().plus(7, ChronoUnit.DAYS));
            }
            bulkOps.updateOne(query, update);
        }
        bulkOps.execute();
    }

    private void resolveSendRefundPaymentMultiCall(SivantisContractLogs unresolvedLog){
        resolveLog(unresolvedLog);

        List<ReturnManaRecord> returnManaRecords = getReturnManaRecords(unresolvedLog.getContractFunctionDetails());
        paymentService.refundPurchasedContent(returnManaRecords, unresolvedLog.getContractTransactionReceipt().transactionHash());
    }

    private List<ReturnManaRecord> getReturnManaRecords(List<ContractFunctionDetails> contractFunctionDetailsList) {
        List<ReturnManaRecord> returnManaRecords = new ArrayList<>();
        for(ContractFunctionDetails contractFunctionDetails: contractFunctionDetailsList){
            ReturnManaRecord returnManaRecord = new ReturnManaRecord(
                    contractFunctionDetails.channelOwnerId(),
                    contractFunctionDetails.contentID(),
                    contractFunctionDetails.channelId(),
                    contractFunctionDetails.manaAmount()
            );
            returnManaRecords.add(returnManaRecord);
        }
        return returnManaRecords;
    }

    private void resolveReturnBidsBatchCall(SivantisContractLogs unresolvedLog){
        List<InterfaceService.ReturnBidsRequest> _request = new ArrayList<>();
        for (String contentId: unresolvedLog.getReturnBidsMapping().keySet()){
            InterfaceService.ReturnBidsRequest returnBidsRequest = new InterfaceService.ReturnBidsRequest(
                    contentId,
                    unresolvedLog.getReturnBidsMapping().get(contentId).stream().map(ContractFunctionDetails::userID).toList()
            );
            _request.add(returnBidsRequest);
        }

        ContractTransactionReceipt contractTransactionReceipt = multiSendHelperService.sendServerBatchReturnBidsCallTransaction(_request, true);
        unresolvedLog.setContractTransactionReceipt(contractTransactionReceipt);
        if(contractTransactionReceipt.contractStatusEnum().equals(ContractStatusEnum.Error)){
            throw new SivantisException("Unable to Resolve Log");
        }
        mongoDBService.save(unresolvedLog);

        List<ReturnManaRecord> returnManaRecords = new ArrayList<>();
        for(String contentId: unresolvedLog.getReturnBidsMapping().keySet()){
            for (ContractFunctionDetails detail: unresolvedLog.getReturnBidsMapping().get(contentId)){
                returnManaRecords.add(new ReturnManaRecord(detail.userID(), contentId, null, detail.manaAmount()));
            }
        }
        paymentService.refundPurchasedContent(returnManaRecords, unresolvedLog.getContractTransactionReceipt().transactionHash());
    }

    

    private void resolveSendManaMultiCall(SivantisContractLogs unresolvedLog){
        ContractTransactionReceipt contractTransactionReceipt = sendServerBatchCallTransaction(unresolvedLog.getContractFunctionDetails(), unresolvedLog.getBatchContractFunctionEnum());
        unresolvedLog.setContractTransactionReceipt(contractTransactionReceipt);
        if(contractTransactionReceipt.contractStatusEnum().equals(ContractStatusEnum.Error)){
            throw new SivantisException("Unable to Resolve Log");
        }
        BigDecimal manaAmount = unresolvedLog.getContractFunctionDetails().stream()
                .map(ContractFunctionDetails::manaAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        unresolvedLog.setTotalManaAmount(manaAmount);
        unresolvedLog.setManaToCompany(manaAmount.divide(BigDecimal.valueOf(10), RoundingMode.UP));

        mongoDBService.save(unresolvedLog);
    }

    private InterfaceService loadInterfaceService(org.web3j.crypto.Credentials credentials, GasFees gasFees, BigInteger gasLimit){
        return InterfaceService.load(interfaceModuleAddress, web3JService.web3j, credentials, new StaticGasProvider(gasFees.maxPriorityFeePerGas(), gasLimit));
    }

    private BigInteger getGasLimit(ContractFunctionEnum contractFunctionEnum){
        return gasLimitService.getGasLimit(contractFunctionEnum, 1).multiply(BigInteger.valueOf(13).divide(BigInteger.valueOf(10)));
    }

    private SivantisContractLogs createBidServiceLogs(ContractFunctionDetails contractFunctionDetails){
        ArrayList<ContractFunctionDetails> contractFunctionDetailsList = new ArrayList<>();
        contractFunctionDetailsList.add(contractFunctionDetails);
        return SivantisContractLogs.builder()
                .logId(ObjectId.get().toHexString())
                .contractFunctionDetails(contractFunctionDetailsList)
                .creationDate(Instant.now())
                .contractEnum(ContractEnum.BidService)
                .transactionCount(1)
                .build();
    }

    private SivantisContractLogs createChannelServiceLogs(ContractFunctionDetails contractFunctionDetails){
        ArrayList<ContractFunctionDetails> contractFunctionDetailsList = new ArrayList<>();
        contractFunctionDetailsList.add(contractFunctionDetails);
        return SivantisContractLogs.builder()
                .logId(ObjectId.get().toHexString())
                .creationDate(Instant.now())
                .contractEnum(ContractEnum.ChannelService)
                .contractFunctionDetails(contractFunctionDetailsList)
                .transactionCount(1)
                .build();
    }


    public ContractTransactionReceipt executeFunctionCall(
            RemoteFunctionCall<TransactionReceipt> functionCall,
            Credentials credentials,
            GasFees gasFees,
            BigInteger gasLimit
    ) {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            return executor.submit(() -> {
                try {
                    globalSemaphore.acquire();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return buildBlackOpsReceipt(null, "Thread interrupted while waiting for execution slot");
                }

                try {
                    String address = credentials.getAddress();
                    String encodedFunctionData = functionCall.encodeFunctionCall();

                    BigInteger nonce = nonceService.getNextNonce(address);
                    if (nonce == null) {
                        return buildBlackOpsReceipt(null, "Recovery failed: nonce record still null after reset");
                    }

                    long chainId = "dev".equals(environment) ? 31337L : 137L;
                    BigInteger bufferedGasLimit = gasLimit.multiply(BigInteger.valueOf(13)).divide(BigInteger.valueOf(10));

                    RawTransaction rawTransaction = RawTransaction.createTransaction(
                            chainId,
                            nonce,
                            bufferedGasLimit,
                            interfaceModuleAddress,
                            BigInteger.ZERO,
                            encodedFunctionData,
                            gasFees.maxPriorityFeePerGas(),
                            gasFees.maxFeePerGas()
                    );

                    byte[] signedMessage = TransactionEncoder.signMessage(rawTransaction, credentials);
                    String hexValue = Numeric.toHexString(signedMessage);

                    EthSendTransaction ethSendTx;
                    try {
                        ethSendTx = web3JService.web3j.ethSendRawTransaction(hexValue).send();
                    } catch (IOException e) {
                        nonceService.resetNonceFromChain(address);
                        return buildBlackOpsReceipt(null, e.getMessage() != null ? e.getMessage() : "IOException during broadcast");
                    }

                    if (ethSendTx.hasError()) {
                        nonceService.resetNonceFromChain(address);
                        return buildBlackOpsReceipt(
                                ethSendTx.getTransactionHash(),
                                ethSendTx.getError().getMessage() != null ? ethSendTx.getError().getMessage() : "Transaction rejected by node"
                        );
                    }

                    String txHash = ethSendTx.getTransactionHash();
                    return pollForReceipt(txHash);
                } finally {
                    globalSemaphore.release();
                }
            }).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return buildBlackOpsReceipt(null, "Execution interrupted");
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            return buildBlackOpsReceipt(null, cause != null ? cause.getMessage() : "Virtual thread execution failed");
        }
    }

    private ContractTransactionReceipt pollForReceipt(String txHash) {
        try {
            PollingTransactionReceiptProcessor processor =
                    new PollingTransactionReceiptProcessor(web3JService.web3j, 1500, 60);
            TransactionReceipt receipt = processor.waitForTransactionReceipt(txHash);

            if (!receipt.isStatusOK()) {
                return buildBlackOpsReceipt(txHash, receipt.getRevertReason() != null ? receipt.getRevertReason() : "Transaction reverted on-chain (status 0x0)");
            }

            return ContractTransactionReceipt.builder()
                    .transactionHash(receipt.getTransactionHash())
                    .contractStatusEnum(ContractStatusEnum.Completed)
                    .gasUsed(receipt.getGasUsed() != null ? new BigDecimal(receipt.getGasUsed()) : null)
                    .build();
        } catch (IOException | TransactionException e) {
            return buildBlackOpsReceipt(txHash, e.getMessage() != null ? e.getMessage() : "Polling failed or timed out");
        }
    }

    private ContractTransactionReceipt buildBlackOpsReceipt(String txHash, String revertReason) {
        return ContractTransactionReceipt.builder()
                .transactionHash(txHash)
                .contractStatusEnum(ContractStatusEnum.BlackOps)
                .revertReason(revertReason)
                .build();
    }

    private SivantisContractLogs createWarChestServiceLogs(ContractFunctionDetails contractFunctionDetails){
        ArrayList<ContractFunctionDetails> contractFunctionDetailsList = new ArrayList<>();
        contractFunctionDetailsList.add(contractFunctionDetails);
        return SivantisContractLogs.builder()
                .logId(ObjectId.get().toHexString())
                .creationDate(Instant.now())
                .contractEnum(ContractEnum.WarChestService)
                .contractFunctionDetails(contractFunctionDetailsList)
                .transactionCount(1)
                .build();
    }

    private ContractTransactionReceipt sendServerBatchCallTransaction(List<ContractFunctionDetails> contractFunctionDetails, ContractFunctionEnum contractFunctionEnum) {
        return multiSendHelperService.sendServerBatchCallTransaction(contractFunctionDetails, contractFunctionEnum,true);
    }

    private List<ClientSideMultiCallPackage> repackageClientMultiCall(SivantisContractLogs unresolvedLog) {
        List<ContractFunctionDetails> functionDetailsList = unresolvedLog.getContractFunctionDetails();

        Set<String> userIds = new HashSet<>();
        Set<String> channelIds = new HashSet<>();
        Set<String> contentIds = new HashSet<>();

        for (ContractFunctionDetails fd : functionDetailsList) {
            switch (fd.contractFunctionEnum()) {
                case AddContentCreator -> userIds.add(fd.userID());
                case AddChannel -> channelIds.add(fd.channelId());
                case ReactivateAuction, CreateNewAuction -> {
                    contentIds.add(fd.contentID());
                    userIds.add(fd.userID());
                }
            }
        }
        Map<String, Users> usersById = new HashMap<>();
        if (!userIds.isEmpty()) {
            Query userQuery = new Query(Criteria.where("_id").in(userIds));
            userQuery.fields().include("_id").include("scheduledPersonalWallet")
                    .include("personalWallet").include("rank");
            usersById = mongoDBService.find(userQuery, Users.class).stream()
                    .collect(Collectors.toMap(Users::getUserId, u -> u));
        }

        Map<String, Channel> channelsById = new HashMap<>();
        if (!channelIds.isEmpty()) {
            Query channelQuery = new Query(Criteria.where("_id").in(channelIds));
            channelQuery.fields().include("_id").include("streamerInfo").include("channelName");
            channelsById = mongoDBService.find(channelQuery, Channel.class).stream()
                    .collect(Collectors.toMap(Channel::getChannelId, c -> c));
        }

        Map<String, Content> contentById = new HashMap<>();
        if (!contentIds.isEmpty()) {
            Query contentQuery = new Query(Criteria.where("_id").in(contentIds));
            contentQuery.fields().include("_id").include("contentType")
                    .include("numbBidders").include("startingCost").include("creatorId");
            contentById = mongoDBService.find(contentQuery, Content.class).stream()
                    .collect(Collectors.toMap(Content::getContentId, c -> c));
        }

        List<ClientSideMultiCallPackage> clientSideMultiCallPackages = new ArrayList<>();
        for (ContractFunctionDetails functionDetails : functionDetailsList) {
            switch (functionDetails.contractFunctionEnum()) {

                case AddContentCreator -> {
                    Users user = requireUser(usersById, functionDetails.userID());
                    Function function = new Function(
                            "addContentCreator",
                            List.of(
                                    new Utf8String(user.getUserId()),
                                    new Address(user.getPersonalWallet()),
                                    new Uint8(user.getRank())
                            ),
                            Collections.emptyList()
                    );
                    clientSideMultiCallPackages.add(buildPackage(function, ContractFunctionEnum.AddContentCreator));
                }
                case AddChannel -> {
                    Channel channel = requireChannel(channelsById, functionDetails.channelId());
                    var highestAWV = channelService.getHighestAWV(
                            channel.getStreamerInfo().stream().map(StreamerInfo::getAverageWeeklyViewers).toList());
                    Function function = new Function(
                            "addChannel",
                            List.of(
                                    new Utf8String(channel.getChannelId()),
                                    new Utf8String(channel.getChannelName()),
                                    new Uint256(Math.round(highestAWV))
                            ),
                            Collections.emptyList()
                    );
                    clientSideMultiCallPackages.add(buildPackage(function, ContractFunctionEnum.AddChannel));
                }
                case ReactivateAuction -> {
                    Content content = requireContent(contentById, functionDetails.contentID());
                    Query creatorQuery = new Query(Criteria.where("_id").is(content.getCreatorId()));
                    creatorQuery.fields().include("_id").include("personalWallet");
                    Users user = mongoDBService.findOptional(creatorQuery, Users.class).orElseThrow(
                            () -> new SivantisException("User not found")
                    );
                    Function function = new Function(
                            "reactivateAuction",
                            List.of(
                                    new Utf8String(content.getContentId()),
                                    new Uint256(content.getNumbBidders()),
                                    new Uint256(content.getStartingCost()),
                                    new Address(user.getPersonalWallet())
                            ),
                            Collections.emptyList()
                    );
                    clientSideMultiCallPackages.add(buildPackage(function, ContractFunctionEnum.ReactivateAuction));
                }
                case CreateNewAuction -> {
                    Content content = requireContent(contentById, functionDetails.contentID());
                    Query creatorQuery = new Query(Criteria.where("_id").is(content.getCreatorId()));
                    creatorQuery.fields().include("_id").include("personalWallet");
                    Users user = mongoDBService.findOptional(creatorQuery, Users.class).orElseThrow(
                            () -> new SivantisException("User not found")
                    );
                    Function function = new Function(
                            "createNewAuction",
                            List.of(
                                    new Utf8String(content.getContentId()),
                                    new Uint256(content.getNumbBidders()),
                                    new Uint256(content.getStartingCost()),
                                    new Address(user.getPersonalWallet())
                            ),
                            Collections.emptyList()
                    );
                    clientSideMultiCallPackages.add(buildPackage(function, ContractFunctionEnum.CreateNewAuction));
                }
            }
        }
        return clientSideMultiCallPackages;
    }

    private ClientSideMultiCallPackage buildPackage(Function function, ContractFunctionEnum enumValue) {
        return ClientSideMultiCallPackage.builder()
                .functionData(multiSendHelperService.buildCall(BigInteger.ZERO, function))
                .contractFunctionDetails(ContractFunctionDetails.builder().contractFunctionEnum(enumValue).build())
                .build();
    }

    private Users requireUser(Map<String, Users> usersById, String userId) {
        Users user = usersById.get(userId);
        if (user == null) {
            throw new SivantisException(String.format("User %s not found", userId));
        }
        return user;
    }

    private Channel requireChannel(Map<String, Channel> channelsById, String channelId) {
        Channel channel = channelsById.get(channelId);
        if (channel == null) {
            throw new SivantisException("Channel Not Found");
        }
        return channel;
    }

    private Content requireContent(Map<String, Content> contentById, String contentId) {
        Content content = contentById.get(contentId);
        if (content == null) {
            throw new SivantisException("Content Not Found");
        }
        return content;
    }

}
