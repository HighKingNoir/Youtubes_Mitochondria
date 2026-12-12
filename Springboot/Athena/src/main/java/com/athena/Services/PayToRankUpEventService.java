package com.athena.Services;


import com.athena.DTO.PassRecord;
import com.athena.Modal.Blockchain.WatcherBlockCheckpoint;
import com.athena.Modal.Lease.LeaseType;
import com.athena.SmartContracts.PayToRankUpService.PayToRankUpSmartContract;
import io.reactivex.Flowable;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.web3j.abi.EventEncoder;
import org.web3j.protocol.core.DefaultBlockParameter;
import org.web3j.protocol.core.methods.request.EthFilter;
import org.web3j.protocol.core.methods.response.EthLog;
import org.web3j.protocol.core.methods.response.Log;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class PayToRankUpEventService {
    private final Web3JService web3JService;
    private final MongoDBService mongoDBService;
    private final PaymentService paymentService;
    private final ContractEventWatcherService watcherService;

    @Value("${contract.payToRankUp.address:}")
    private String payToRankUpServiceAddress;

    @Value("${contract.payToRankUp.start-block:0}")
    private Long defaultStartBlock;

    private static final int CHUNK_SIZE = 2000;

    @EventListener(ApplicationReadyEvent.class)
    public void initializeDistributedWatcher() {
        if (payToRankUpServiceAddress == null || payToRankUpServiceAddress.isEmpty()) {
            return;
        }
        watcherService.watch(
                LeaseType.PayToRankUpEvents,
                this::createPollingFlowable,
                log -> log.getTransactionHash() + ":" + log.getLogIndex(),
                this::dispatchLogBatch,
                null
        );
    }

    /**
     * A unified polling loop that continuously queries from the DB checkpoint to the network head.
     */
    private Flowable<Log> createPollingFlowable() {
        return Flowable.defer(() -> {
            try {
                BigInteger latestBlock = web3JService.web3j.ethBlockNumber().send().getBlockNumber();
                long currentNetworkHead = latestBlock.longValue();
                long lastProcessed = getDbCheckpoint();

                // FIX 1: Detect Anvil reset and roll back checkpoint if chain head is behind DB
                if (currentNetworkHead < lastProcessed) {
                    log.warn("Chain head ({}) is behind DB checkpoint ({}). Node likely reset. Resetting checkpoint.",
                            currentNetworkHead, lastProcessed);
                    resetCheckpoint(defaultStartBlock);
                    lastProcessed = defaultStartBlock;
                }

                if (lastProcessed < currentNetworkHead) {
                    long toBlock = Math.min(currentNetworkHead, lastProcessed + CHUNK_SIZE);
                    long fromBlock = lastProcessed + 1;

                    EthFilter filter = new EthFilter(
                            DefaultBlockParameter.valueOf(BigInteger.valueOf(fromBlock)),
                            DefaultBlockParameter.valueOf(BigInteger.valueOf(toBlock)),
                            payToRankUpServiceAddress
                    );

                    filter.addOptionalTopics(
                            EventEncoder.encode(PayToRankUpSmartContract.ARCHONPASSPURCHASED_EVENT),
                            EventEncoder.encode(PayToRankUpSmartContract.MASTERPASSPURCHASED_EVENT)
                    );
                    List<EthLog.LogResult<?>> logs = web3JService.web3j.ethGetLogs(filter).send().getLogs();

                    if (logs.isEmpty()) {
                        // Update checkpoint only when confident range had no events
                        updateCheckpointIfHigher(toBlock);
                        return Flowable.<Log>empty();
                    } else {
                        List<Log> parsedLogs = new ArrayList<>();
                        for (EthLog.LogResult<?> logResult : logs) {
                            parsedLogs.add((Log) logResult.get());
                        }
                        return Flowable.fromIterable(parsedLogs);
                    }
                } else {
                    return Flowable.<Log>empty().delaySubscription(2, TimeUnit.SECONDS);
                }
            } catch (Exception e) {
                log.error("Polling loop error. Retrying in 5s...", e);
                return Flowable.<Log>empty().delaySubscription(5, TimeUnit.SECONDS);
            }
        }).repeat();
    }

    /**
     * Routes the raw chronological log to the correct specific handler based on its Topic 0 signature.
     */
    private void dispatchLogBatch(List<Log> logs) {
        long highestBlockInBatch = -1;

        List<PayToRankUpSmartContract.ArchonPassPurchasedEventResponse> archonPasses = new ArrayList<>();
        List<PayToRankUpSmartContract.MasterPassPurchasedEventResponse> masterPasses = new ArrayList<>();

        for (Log logResult : logs) {
            try {
                if (logResult.getTopics().isEmpty()) continue;
                String eventSignature = logResult.getTopics().getFirst();

                if (eventSignature.equalsIgnoreCase(EventEncoder.encode(PayToRankUpSmartContract.ARCHONPASSPURCHASED_EVENT))) {
                    archonPasses.add(PayToRankUpSmartContract.getArchonPassPurchasedEventFromLog(logResult));
                } else if (eventSignature.equalsIgnoreCase(EventEncoder.encode(PayToRankUpSmartContract.MASTERPASSPURCHASED_EVENT))) {
                    masterPasses.add(PayToRankUpSmartContract.getMasterPassPurchasedEventFromLog(logResult));
                }

                // Track the highest block we've seen so far
                long currentBlockNum = logResult.getBlockNumber().longValue();
                if (currentBlockNum > highestBlockInBatch) {
                    highestBlockInBatch = currentBlockNum;
                }
            } catch (Exception e) {
                // Ensure a single faulty event doesn't crash the entire batch processing
                log.error("Failed to process event log in batch. TxHash: {}", logResult.getTransactionHash(), e);
            }
        }

        if (!archonPasses.isEmpty()) handleArchonPassEvents(archonPasses);
        if (!masterPasses.isEmpty()) handleMasterEvents(masterPasses);

        if (highestBlockInBatch != -1) {
            updateCheckpointIfHigher(highestBlockInBatch);
        }
    }

    private void handleMasterEvents(List<PayToRankUpSmartContract.MasterPassPurchasedEventResponse> masterPasses) {
        List<PassRecord> batchRequests = masterPasses.stream()
                .map(event -> PassRecord.builder()
                        .userId(event.userId)
                        .transactionHash(event.log.getTransactionHash())
                        .build())
                .toList();
        paymentService.masterPass(batchRequests);
    }

    private void handleArchonPassEvents(List<PayToRankUpSmartContract.ArchonPassPurchasedEventResponse> archonPasses) {
        List<PassRecord> batchRequests = archonPasses.stream()
                .map(event -> PassRecord.builder()
                        .userId(event.userId)
                        .transactionHash(event.log.getTransactionHash())
                        .build())
                .toList();
        paymentService.archonPass(batchRequests);
    }


    private long getDbCheckpoint() {
        Query query = new Query(Criteria.where("_id").is(LeaseType.PayToRankUpEvents.name()));
        return mongoDBService.findOptional(query, WatcherBlockCheckpoint.class)
                .map(WatcherBlockCheckpoint::getLastProcessedBlock)
                .orElse(defaultStartBlock);
    }

    private void updateCheckpointIfHigher(long blockNumber) {
        Query query = new Query(Criteria.where("_id").is(LeaseType.PayToRankUpEvents.name()));
        Update update = new Update().max("lastProcessedBlock", blockNumber);
        mongoDBService.upsert(query, update, WatcherBlockCheckpoint.class);
    }

    private void resetCheckpoint(long blockNumber) {
        Query query = new Query(Criteria.where("_id").is(LeaseType.PayToRankUpEvents.name()));
        Update update = new Update().set("lastProcessedBlock", blockNumber);
        mongoDBService.upsert(query, update, WatcherBlockCheckpoint.class);
    }
}
