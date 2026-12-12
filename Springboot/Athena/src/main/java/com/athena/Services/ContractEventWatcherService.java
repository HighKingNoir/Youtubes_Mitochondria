package com.athena.Services;


import com.athena.Modal.Lease.LeaseType;
import com.athena.Modal.ProcessedChangeEvent;
import com.athena.Watcher.Sessions.ContractEventWatcherSession;
import com.athena.Watcher.WatcherRuntime;
import com.athena.Watcher.WatcherSession;
import com.mongodb.MongoBulkWriteException;
import com.mongodb.bulk.BulkWriteError;
import org.springframework.dao.DuplicateKeyException;
import io.reactivex.Flowable;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.BulkOperationException;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContractEventWatcherService {

    private final WatcherRuntime watcherRuntime;
    private final MongoDBService mongoDBService;
    private final Semaphore globalConcurrencyLimiter = new Semaphore(20);

    /**
     * Subscribes to a single contract event stream.
     */
    public <T> void watch(
            LeaseType leaseType,
            Supplier<Flowable<T>> flowableSupplier,
            Function<T, String> eventIdExtractor,
            Consumer<List<T>> batchHandler,
            Runnable catchUpLogic
    ) {
        Supplier<WatcherSession> watchLogic = () -> {
            Thread executionThread = Thread.currentThread();

            Flowable<T> eventFlowable = flowableSupplier.get();

            Disposable disposable = eventFlowable
                    .buffer(1, TimeUnit.SECONDS, 100)
                    .filter(batch -> !batch.isEmpty())
                    .subscribeOn(Schedulers.io())
                    .subscribe(
                            batch -> processBatch(batch, eventIdExtractor, batchHandler),
                            error -> {
                                log.error("Underlying Web3j event stream crashed for lease {}", leaseType, error);
                                executionThread.interrupt();
                            }
                    );

            return new ContractEventWatcherSession(disposable);
        };

        watcherRuntime.register(leaseType, watchLogic, catchUpLogic);
    }

    private <T> void processBatch(
            List<T> batch,
            Function<T, String> eventIdExtractor,
            Consumer<List<T>> batchHandler
    ) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        // 1. Perform batch idempotency check in a SINGLE MongoDB round-trip
        List<T> validEvents = acquireBatchIdempotency(batch, eventIdExtractor);

        if (validEvents.isEmpty()) {
            return;
        }

        // 2. Dispatch valid batch using virtual thread & semaphore slot
        try {
            globalConcurrencyLimiter.acquire();
            Thread.startVirtualThread(() -> {
                try {
                    batchHandler.accept(validEvents);
                } catch (Exception e) {
                    log.error("Unhandled processing failure during batch dispatch", e);
                } finally {
                    globalConcurrencyLimiter.release();
                }
            });
        } catch (InterruptedException e) {
            log.info("Watcher stream received shutdown signal while waiting for concurrency slot capacity.");
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Deduplicates and acquires idempotency locks for an entire batch in 1 MongoDB call.
     */
    private <T> List<T> acquireBatchIdempotency(
            List<T> batch,
            Function<T, String> eventIdExtractor
    ) {
        Map<String, T> uniqueEventsMap = new LinkedHashMap<>();
        for (T event : batch) {
            String eventId = eventIdExtractor.apply(event);
            uniqueEventsMap.putIfAbsent(eventId, event);
        }

        List<String> eventIds = new ArrayList<>(uniqueEventsMap.keySet());
        List<T> uniqueEvents = new ArrayList<>(uniqueEventsMap.values());

        List<ProcessedChangeEvent> docsToInsert = eventIds.stream()
                .map(ProcessedChangeEvent::fromEventId)
                .toList();

        Set<Integer> failedIndices = new HashSet<>();

        try {
            BulkOperations bulkOps = mongoDBService.bulkOps(
                    BulkOperations.BulkMode.UNORDERED,
                    ProcessedChangeEvent.class
            );
            bulkOps.insert(docsToInsert);
            bulkOps.execute();
            return uniqueEvents;
        } catch (BulkOperationException e) {
            if (e.getCause() instanceof MongoBulkWriteException mongoError) {
                extractFailedIndices(mongoError, failedIndices);
            } else {
                log.error("Failed executing bulk idempotency check", e);
                return Collections.emptyList();
            }
        } catch (MongoBulkWriteException e) {
            extractFailedIndices(e, failedIndices);
        } catch (Exception e) {
            log.error("Unexpected error during bulk idempotency check", e);
            return Collections.emptyList();
        }

        List<T> acquiredEvents = new ArrayList<>();
        for (int i = 0; i < uniqueEvents.size(); i++) {
            if (!failedIndices.contains(i)) {
                acquiredEvents.add(uniqueEvents.get(i));
            }
        }

        return acquiredEvents;
    }

    private void extractFailedIndices(MongoBulkWriteException e, Set<Integer> failedIndices) {
        for (BulkWriteError writeError : e.getWriteErrors()) {
            if (writeError.getCode() == 11000) {
                failedIndices.add(writeError.getIndex());
            } else {
                log.error("Non-duplicate write error during bulk idempotency check: {}", writeError.getMessage());
            }
        }
    }
}
