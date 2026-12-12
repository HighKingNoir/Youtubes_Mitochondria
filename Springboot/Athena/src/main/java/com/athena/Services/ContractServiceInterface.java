package com.athena.Services;


import com.athena.DTO.WatchNowPayLaterRecord;
import com.athena.Modal.Blockchain.ClientSideMultiCallPackage;
import com.athena.Modal.Blockchain.ContractFunctionDetails;
import com.athena.Modal.Blockchain.ContractFunctionEnum;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Message.Message;
import com.athena.Modal.Transactions.*;
import com.athena.Modal.WatchNowPayLater.WatchNowPayLater;
import com.athena.Modal.WatchNowPayLater.WatchNowPayLaterEnum;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.web3j.abi.datatypes.*;
import org.web3j.abi.datatypes.generated.Uint256;
import org.web3j.abi.datatypes.generated.Uint8;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class ContractServiceInterface {


    private final ClientSideMultiSendContractService clientSideMultiSendContractService;
    private final MultiSendHelperService multiSendHelperService;
    private final PaymentService paymentService;
    private final MongoDBService mongoDBService;

    //BidService
    // @dev Creates a new auction struct in the bid Service contract
    public void createNewAuction(String contentID, int maxWinners, int minEntryCost, String creatorAddress) {
        Function function = new Function(
                "createNewAuction",
                List.of(
                        new Utf8String(contentID),
                        new Uint256(maxWinners),
                        new Uint256(minEntryCost),
                        new Address(creatorAddress)
                ),
                Collections.emptyList()
        );
        var contractFunctionDetails = ContractFunctionDetails.builder()
                .contractFunctionEnum(ContractFunctionEnum.CreateNewAuction)
                .contentID(contentID)
                .build();
        var clientSideMultiCallPackage = ClientSideMultiCallPackage.builder()
                .packageId(ObjectId.get().toHexString())
                .contractFunctionDetails(contractFunctionDetails)
                .functionData(multiSendHelperService.buildCall(BigInteger.ZERO, function))
                .build();
        clientSideMultiSendContractService.addToQueue(clientSideMultiCallPackage);
    }

    public void reactivateAuction(Content content, String creatorAddress)  {
        Function function = new Function(
                "reactivateAuction",
                List.of(
                        new Utf8String(content.getContentId()),
                        new Uint256(content.getNumbBidders()),
                        new Uint256(content.getStartingCost()),
                        new Address(creatorAddress)
                ),
                Collections.emptyList()
        );
        var contractFunctionDetails = ContractFunctionDetails.builder()
                .contractFunctionEnum(ContractFunctionEnum.ReactivateAuction)
                .contentID(content.getContentId())
                .build();
        var clientSideMultiCallPackage = ClientSideMultiCallPackage.builder()
                .packageId(ObjectId.get().toHexString())
                .contractFunctionDetails(contractFunctionDetails)
                .functionData(multiSendHelperService.buildCall(BigInteger.ZERO, function))
                .build();
        clientSideMultiSendContractService.addToQueue(clientSideMultiCallPackage);
    }

    //ChannelSmartContract
    public void createChannel(String channelId, String channelName, Double averageWeeklyViewers, String ownerId)  {
        Function function = new Function(
                "addChannel",
                List.of(
                        new Utf8String(channelId),
                        new Utf8String(channelName),
                        new Uint256(Math.round(averageWeeklyViewers))
                ),
                Collections.emptyList()
        );
        var contractFunctionDetails = ContractFunctionDetails.builder()
                .contractFunctionEnum(ContractFunctionEnum.AddChannel)
                .channelId(channelId)
                .channelOwnerId(ownerId)
                .build();
        var clientSideMultiCallPackage = ClientSideMultiCallPackage.builder()
                .packageId(ObjectId.get().toHexString())
                .contractFunctionDetails(contractFunctionDetails)
                .functionData(multiSendHelperService.buildCall(BigInteger.ZERO, function))
                .build();
        clientSideMultiSendContractService.addToQueue(clientSideMultiCallPackage);
    }

    public void payForContent(
            String channelId,
            String contentID,
            String contentCreatorID,
            String contentType,
            String channelOwnerId,
            Double priceOfMana,
            Double averageWeeklyViewers
    )  {
        var contentPricePerPerson = priceOfContent(contentType);
        var totalManaAmount = contentPricePerPerson * averageWeeklyViewers / priceOfMana;
        var contractFunctionDetails = ContractFunctionDetails.builder()
                .channelId(channelId)
                .contentID(contentID)
                .userID(contentCreatorID)
                .channelOwnerId(channelOwnerId)
                .manaAmount(BigDecimal.valueOf(totalManaAmount))
                .contentPricePerPerson(contentPricePerPerson)
                .build();
        mongoDBService.insert(PayForContentTransaction.builder()
                .transactionId(ObjectId.get().toHexString())
                .contractFunctionDetails(contractFunctionDetails)
                .build());
    }

    public void watchNowPayLaterBulk(
            String channelId,
            ArrayList<WatchNowPayLaterRecord> watchNowPayLaterRecords,
            String channelOwnerId,
            int paymentIncrements,
            Double priceOfMana,
            Double averageWeeklyViewers
    )  {
        BulkOperations watchNowPayLaterBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, WatchNowPayLater.class);
        BulkOperations transactionBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, WatchNowPayLaterTransaction.class);

        for (WatchNowPayLaterRecord watchNowPayLaterRecord : watchNowPayLaterRecords) {
            var contentPricePerPerson = priceOfContent(watchNowPayLaterRecord.contentType());
            var totalManaAmount = contentPricePerPerson * averageWeeklyViewers / priceOfMana;
            var contractFunctionDetails = ContractFunctionDetails.builder()
                    .contractFunctionEnum(ContractFunctionEnum.WatchNowPayLater)
                    .contentID(watchNowPayLaterRecord.contentID())
                    .channelId(channelId)
                    .userID(watchNowPayLaterRecord.contentCreatorID())
                    .channelOwnerId(channelOwnerId)
                    .manaAmount(BigDecimal.valueOf(totalManaAmount))
                    .paymentIncrements(paymentIncrements)
                    .contentPricePerPerson(contentPricePerPerson)
                    .build();
            transactionBulkOps.insert(WatchNowPayLaterTransaction.builder()
                    .transactionId(ObjectId.get().toHexString())
                    .contractFunctionDetails(contractFunctionDetails)
                    .build());
            var watchNowPlayLater = WatchNowPayLater.builder()
                    .watchNowPlayLaterId(ObjectId.get().toHexString())
                    .channelId(channelId)
                    .contentID(watchNowPayLaterRecord.contentID())
                    .watchNowPayLaterEnum(WatchNowPayLaterEnum.Unpaid)
                    .manaIncrements(BigDecimal.valueOf(totalManaAmount / paymentIncrements))
                    .paymentsLeft(paymentIncrements - 1)
                    .nextPaymentDate(Instant.now().plus(7, ChronoUnit.DAYS))
                    .build() ;
            watchNowPayLaterBulkOps.insert(watchNowPlayLater);
        }
        transactionBulkOps.execute();
        watchNowPayLaterBulkOps.execute();
    }

    public void watchNowPayLater(
            String channelId,
            String contentID,
            String contentCreatorID,
            String contentType,
            String channelOwnerId,
            int paymentIncrements,
            Double priceOfMana,
            Double averageWeeklyViewers
    )  {
        var contentPricePerPerson = priceOfContent(contentType);
        var totalManaAmount = contentPricePerPerson * averageWeeklyViewers / priceOfMana;
        var contractFunctionDetails = ContractFunctionDetails.builder()
                .contractFunctionEnum(ContractFunctionEnum.WatchNowPayLater)
                .contentID(contentID)
                .channelId(channelId)
                .userID(contentCreatorID)
                .channelOwnerId(channelOwnerId)
                .manaAmount(BigDecimal.valueOf(totalManaAmount))
                .paymentIncrements(paymentIncrements)
                .contentPricePerPerson(contentPricePerPerson)
                .build();
        mongoDBService.insert(WatchNowPayLaterTransaction.builder()
                .transactionId(ObjectId.get().toHexString())
                .contractFunctionDetails(contractFunctionDetails)
                .build());
        var watchNowPlayLater = WatchNowPayLater.builder()
                .watchNowPlayLaterId(ObjectId.get().toHexString())
                .channelId(channelId)
                .contentID(contentID)
                .watchNowPayLaterEnum(WatchNowPayLaterEnum.Unpaid)
                .manaIncrements(BigDecimal.valueOf(totalManaAmount / paymentIncrements))
                .paymentsLeft(paymentIncrements - 1)
                .nextPaymentDate(Instant.now().plus(7, ChronoUnit.DAYS))
                .build() ;
        mongoDBService.save(watchNowPlayLater);
    }

    public void updateAverageWeeklyViewers(String channelId, Double newAverageWeeklyViewers)  {
        var contractFunctionDetails = ContractFunctionDetails.builder()
                .contractFunctionEnum(ContractFunctionEnum.UpdateAverageWeeklyViewers)
                .channelId(channelId)
                .newAverageWeeklyViewers(Math.round(newAverageWeeklyViewers))
                .build();
        mongoDBService.insert(UpdateAverageWeeklyViewersTransactions.builder()
                .transactionId(ObjectId.get().toHexString())
                .contractFunctionDetails(contractFunctionDetails)
                .build());
    }

    public void changeChannelName(
            String channelId,
            String channelOwnerId,
            String newChannelName
    ) {
        Function function = new Function(
                "changeChannelName",
                List.of(
                        new Utf8String(channelId),
                        new Utf8String(newChannelName)
                ),
                Collections.emptyList()
        );
        var contractFunctionDetails = ContractFunctionDetails.builder()
                .contractFunctionEnum(ContractFunctionEnum.ChangeChannelName)
                .channelId(channelId)
                .channelOwnerId(channelOwnerId)
                .build();
        var clientSideMultiCallPackage = ClientSideMultiCallPackage.builder()
                .packageId(ObjectId.get().toHexString())
                .contractFunctionDetails(contractFunctionDetails)
                .functionData(multiSendHelperService.buildCall(BigInteger.ZERO, function))
                .build();
        clientSideMultiSendContractService.addToQueue(clientSideMultiCallPackage);
    }


    //WarChestService
    public void addContentCreator(String creatorID, String creatorPersonalWallet, int rank)  {
        Function function = new Function(
                "addContentCreator",
                List.of(
                        new Utf8String(creatorID),
                        new Address(creatorPersonalWallet),
                        new Uint8(rank)
                ),
                Collections.emptyList()
        );
        var contractFunctionDetails = ContractFunctionDetails.builder()
                .contractFunctionEnum(ContractFunctionEnum.AddContentCreator)
                .userID(creatorID)
                .build();
        var clientSideMultiCallPackage = ClientSideMultiCallPackage.builder()
                .packageId(ObjectId.get().toHexString())
                .contractFunctionDetails(contractFunctionDetails)
                .functionData(multiSendHelperService.buildCall(BigInteger.ZERO, function))
                .build();
        clientSideMultiSendContractService.addToQueue(clientSideMultiCallPackage);
    }

    public void refundPayment(
            String creatorID,
            String contentID,
            String channelId,
            String channelOwnerID,
            BigDecimal manaAmount
    )  {
        var contractFunctionDetails = ContractFunctionDetails.builder()
                .contractFunctionEnum(ContractFunctionEnum.SendRefundPayment)
                .manaAmount(manaAmount)
                .userID(creatorID)
                .contentID(contentID)
                .channelId(channelId)
                .channelOwnerId(channelOwnerID)
                .build();
        mongoDBService.insert(SendRefundPaymentTransaction.builder()
                .transactionId(ObjectId.get().toHexString())
                .contractFunctionDetails(contractFunctionDetails)
                .build());
        paymentService.pendingChannelRefundPurchasedContent(channelId, channelOwnerID, contentID);
    }


    public void refundWatchNowPayLaterPayment(
            String creatorID,
            String contentID,
            String channelId,
            String channelOwnerId,
            BigDecimal manaAmount
    )  {
        var contractFunctionDetails = ContractFunctionDetails.builder()
                .contractFunctionEnum(ContractFunctionEnum.SendWatchNowPayLaterRefundPayment)
                .manaAmount(manaAmount)
                .userID(creatorID)
                .contentID(contentID)
                .channelId(channelId)
                .channelOwnerId(channelOwnerId)
                .build();
        mongoDBService.insert(SendWatchNowPayLaterRefundPaymentTransactions.builder()
                .transactionId(ObjectId.get().toHexString())
                .contractFunctionDetails(contractFunctionDetails)
                .build());

        paymentService.pendingChannelRefundPurchasedContent(channelId, channelOwnerId, contentID);
    }


    public void updatePersonalWallet(String creatorID, String _newPersonalWallet) {
        var contractFunctionDetails = ContractFunctionDetails.builder()
                .contractFunctionEnum(ContractFunctionEnum.UpdatePersonalWallet)
                .userID(creatorID)
                .newPersonalWallet(_newPersonalWallet)
                .build();
        mongoDBService.insert(UpdatePersonalWalletTransaction.builder()
                .transactionId(ObjectId.get().toHexString())
                .contractFunctionDetails(contractFunctionDetails)
                .build());
    }


    public Double priceOfContent(String contentType){
        return switch (contentType){
            case "Short Film" -> .05;
            case "Sport", "Concert" -> .1;
            case "Movie" -> .2;
            default -> throw new IllegalStateException("Unexpected value: " + contentType);
        };
    }

}

