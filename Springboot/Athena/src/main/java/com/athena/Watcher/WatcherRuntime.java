package com.athena.Watcher;


import com.athena.Modal.Lease.LeaseType;
import com.athena.Services.LeaseService;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.*;
import java.util.function.Supplier;


@Slf4j
@Service
@RequiredArgsConstructor
public class WatcherRuntime {

    private final LeaseService leaseService;
    private final ConcurrentHashMap<LeaseType, WatcherHandle> watchers = new ConcurrentHashMap<>();

    private volatile boolean running = true;

    public WatcherHandle register(
            LeaseType leaseType,
            Supplier<WatcherSession> watchLogic,
            Runnable catchUpLogic
    ) {
        return watchers.computeIfAbsent(leaseType, id -> {
            WatcherHandle handle = new WatcherHandle(leaseType, watchLogic, catchUpLogic);
            handle.start();
            return handle;
        });
    }

    @PreDestroy
    public void shutdown() {
        log.info("Initiating graceful shutdown of all Watcher sessions...");
        running = false;
        watchers.values().forEach(WatcherHandle::stop);
        watchers.clear();
    }

    @RequiredArgsConstructor
    public class WatcherHandle {
        private final LeaseType leaseType;
        private final Supplier<WatcherSession> watchLogic;
        private final Runnable catchUpLogic;

        private volatile boolean active = true;
        private volatile Thread watcherThread;

        void start() {
            watcherThread = Thread.startVirtualThread(this::leaderLoop);
        }

        void stop() {
            active = false;
            if (watcherThread != null) {
                watcherThread.interrupt();
            }
        }

        private void leaderLoop() {
            final Duration baseBackoff = Duration.ofSeconds(1);
            final Duration maxBackoff = Duration.ofSeconds(15);

            while (active && running) {
                try {
                    Duration backoff = baseBackoff;

                    while (active && running && !leaseService.tryAcquire(leaseType)) {
                        long jitterMs = ThreadLocalRandom.current().nextLong(500);
                        Duration sleepTime = backoff.plusMillis(jitterMs);

                        Thread.sleep(sleepTime);

                        backoff = backoff.multipliedBy(2);
                        if (backoff.compareTo(maxBackoff) > 0) backoff = maxBackoff;
                    }

                    if (!active || !running) break;

                    try {
                        runLogic();
                    } catch (Exception e) {
                        log.error("Fatal error in watcher execution for {}. Releasing lock.", leaseType, e);
                    } finally {
                        leaseService.release(leaseType);
                    }

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }

        private void runLogic() throws InterruptedException {
            if (catchUpLogic != null) {
                catchUpLogic.run();
            }

            Thread mainWatcherThread = Thread.currentThread();
            Thread renewalThread = Thread.startVirtualThread(() -> renewLoop(mainWatcherThread));

            try (WatcherSession _ = watchLogic.get()) {
                Thread.sleep(Long.MAX_VALUE);
            } catch (InterruptedException e) {
                log.info("Watcher loop interrupted for {}. Closing network session.", leaseType);
            } finally {
                renewalThread.interrupt();
            }
        }

        private void renewLoop(Thread mainWatcherThread) {
            try {
                while (active && running && !Thread.currentThread().isInterrupted()) {
                    Thread.sleep(10_000);

                    if (!leaseService.renew(leaseType)) {
                        log.error("CRITICAL: Lost lease for {}. Sending kill signal to network watcher.", leaseType);
                        mainWatcherThread.interrupt();
                        return;
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
