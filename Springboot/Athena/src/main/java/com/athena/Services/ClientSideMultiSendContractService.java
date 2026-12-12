package com.athena.Services;


import com.athena.Modal.Blockchain.BlockchainInteractionStatusEnum;
import com.athena.Modal.Blockchain.ClientSideMultiCallPackage;
import com.athena.Modal.Job.JobType;
import com.athena.Modal.Job.Jobs;
import com.athena.Modal.Lease.LeaseType;
import com.athena.SmartContracts.ChannelService.ChannelSmartContract;
import org.springframework.dao.DuplicateKeyException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.web3j.tx.gas.DefaultGasProvider;
import org.web3j.utils.Convert;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@Slf4j
@RequiredArgsConstructor
public class ClientSideMultiSendContractService {

    private final TimedLeaseExecutor timedLeaseExecutor;
    private final MongoDBService mongoDBService;
    private final Web3JService web3JService;

    @Value("${spring.profiles.active:dev}")
    private String environment;

    @Value("${contract.channel.address}")
    private String ChannelServiceAddress;

    public void addToQueue(ClientSideMultiCallPackage clientSideMultiCallPackage){
        clientSideMultiCallPackage.setStatus(BlockchainInteractionStatusEnum.Awaiting);
        clientSideMultiCallPackage.setCreationDate(Instant.now());
        mongoDBService.insert(clientSideMultiCallPackage);
    }


    @EventListener(ApplicationReadyEvent.class)
    public void startWatcher() {
        Duration minDelay = Duration.ofMinutes(2);
        Duration maxDelay = Duration.ofMinutes(3);
        if ("dev".equals(environment)) {
            minDelay = Duration.ofSeconds(3);
            maxDelay = Duration.ofSeconds(5);
        }
        timedLeaseExecutor.start(
                LeaseType.ClientSideMultiCallMetaData,
                this::runClientSideMultiCallJob,
                minDelay,
                maxDelay
        );
    }

    private void runClientSideMultiCallJob() {
        long count = "dev".equals(environment) ? 1L : 100L;
        boolean hasOneHundredDocuments = mongoDBService.getCollection(
                mongoDBService.getCollectionName(ClientSideMultiCallPackage.class)
        ).countDocuments() >= count;
        if(hasOneHundredDocuments) {
            try {
                mongoDBService.insert(
                        Jobs.builder()
                                .jobType(JobType.ClientSideMultiCall)
                                .build()
                );
            } catch (DuplicateKeyException ignored) {}
            return;
        }

        Instant fiveMinutesAgo = Instant.now().minus(5, ChronoUnit.MINUTES);
        Query query = new Query(Criteria.where("creationDate").lte(fiveMinutesAgo)
                .and("status").is(BlockchainInteractionStatusEnum.Awaiting));
        boolean hasOldPackage = mongoDBService.exists(query, ClientSideMultiCallPackage.class);

        if(hasOldPackage) {
            try {
                mongoDBService.insert(
                        Jobs.builder()
                                .jobType(JobType.ClientSideMultiCall)
                                .build()
                );
            } catch (DuplicateKeyException ignored) {}
        }


    }


    public boolean hasSufficientChannelBalance(
            String channelId,
            Double manaPrice,
            Double averageWeeklyViewers,
            String contentType,
            Integer numberOfPayments,
            Double pendingChannelPurchasesManaAmount
    ) {
        DefaultGasProvider contractGasProvider = new DefaultGasProvider();
        var readonly = new org.web3j.tx.ReadonlyTransactionManager(web3JService.web3j, ChannelServiceAddress);
        var channelService = ChannelSmartContract.load(ChannelServiceAddress, web3JService.web3j, readonly, contractGasProvider);
        var result = channelService.getChannelBalance(channelId);
        BigInteger weiBalance;
        try {
            weiBalance = result.send();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        var manaNeeded = (averageWeeklyViewers * priceOfContent(contentType)) / manaPrice;
        var channelManaBalance = Convert.fromWei(weiBalance.toString(), Convert.Unit.ETHER).doubleValue();
        return channelManaBalance >= (manaNeeded / numberOfPayments) + pendingChannelPurchasesManaAmount;
    }

    public Double channelBalance(
            String channelId,
            Double pendingChannelPurchasesManaAmount
    ) {
        DefaultGasProvider contractGasProvider = new DefaultGasProvider();
        var readonly = new org.web3j.tx.ReadonlyTransactionManager(web3JService.web3j, ChannelServiceAddress);
        var channelService = ChannelSmartContract.load(ChannelServiceAddress, web3JService.web3j, readonly, contractGasProvider);
        var result = channelService.getChannelBalance(channelId);
        BigInteger weiBalance;
        try {
            weiBalance = result.send();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return Convert.fromWei(weiBalance.toString(), Convert.Unit.ETHER).doubleValue() - pendingChannelPurchasesManaAmount;
    }


    private Double priceOfContent(String contentType){
        return switch (contentType){
            case "Short Film" -> .05;
            case "Sport", "Concert" -> .1;
            case "Movie" -> .2;
            default -> throw new IllegalStateException("Unexpected value: " + contentType);
        };
    }

}
