package com.athena.Services;


import com.athena.Modal.Lease.LeaseType;
import com.athena.Modal.ProcessedChangeEvent;
import com.athena.Watcher.Sessions.MongoChangeStreamSession;
import com.athena.Watcher.WatcherRuntime;
import com.athena.Watcher.WatcherSession;
import org.springframework.dao.DuplicateKeyException;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.model.changestream.ChangeStreamDocument;
import com.mongodb.client.model.changestream.FullDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChangeStreamService {

    private final MongoTemplate mongoTemplate;
    private final WatcherRuntime watcherRuntime;
    private final MongoDBService mongoDBService;
    private final Semaphore globalConcurrencyLimiter = new Semaphore(20);

    public void watch(
            LeaseType leaseType,
            String collectionName,
            FullDocument fullDocument,
            Consumer<ChangeStreamDocument<Document>> handler,
            Runnable catchUpLogic
    ) {

        Supplier<WatcherSession> watchLogic = () -> {
            Thread executionThread = Thread.currentThread();
            try (MongoCursor<ChangeStreamDocument<Document>> cursor = mongoTemplate.getCollection(collectionName)
                    .watch()
                    .fullDocument(fullDocument)
                    .iterator())
            {
                while (cursor.hasNext()) {
                    if (Thread.interrupted()) {
                        throw new CancellationException("Change stream watcher thread was explicitly cancelled.");
                    }

                    ChangeStreamDocument<Document> event = cursor.next();
                    if (!tryAcquireIdempotency(event)) {
                        continue;
                    }

                    try {
                        globalConcurrencyLimiter.acquire();
                        Thread.startVirtualThread(() -> {
                            try {
                                handler.accept(event);
                            } catch (Exception e) {
                                log.error("Unhandled processing failure during event dispatch: {}", event.getResumeToken(), e);
                            } finally {
                                globalConcurrencyLimiter.release();
                            }
                        });
                    } catch (InterruptedException e) {
                        log.info("Watcher stream received shutdown signal while waiting for concurrency slot capacity.");
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            } catch (Exception e) {
                log.error("Underlying MongoDB Change Stream cursor crashed or dropped connection", e);
                throw e;
            }
            return new MongoChangeStreamSession(executionThread);
        };
        watcherRuntime.register(leaseType, watchLogic, catchUpLogic);
    }

    /**
     * Deduplicates incoming tokens using unique index mechanics.
     */
    private boolean tryAcquireIdempotency(ChangeStreamDocument<Document> event) {
        try {
            mongoDBService.insert(
                    ProcessedChangeEvent.fromResumeToken(event.getResumeToken())
            );
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }
}