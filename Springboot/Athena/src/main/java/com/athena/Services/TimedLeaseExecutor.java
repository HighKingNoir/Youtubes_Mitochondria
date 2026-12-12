package com.athena.Services;


import com.athena.Modal.Lease.LeaseType;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;
import java.util.concurrent.*;


@Service
@Slf4j
@RequiredArgsConstructor
public class TimedLeaseExecutor {

    private final LeaseService leaseService;
    private static final Duration RENEW_INTERVAL = Duration.ofSeconds(10);
    private static final Duration BASE_BACKOFF = Duration.ofSeconds(1);
    private static final Duration MAX_BACKOFF = Duration.ofSeconds(30);

    public void start(LeaseType leaseType, Runnable task, Duration minDelay, Duration maxDelay) {
        Thread.startVirtualThread(() -> executeWithLease(leaseType, task, minDelay, maxDelay));
    }

    private void executeWithLease(LeaseType leaseType, Runnable task, Duration minDelay, Duration maxDelay) {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                acquireWithBackoff(leaseType);

                Thread taskThread = Thread.currentThread();
                Thread renewalThread = Thread.startVirtualThread(() -> runRenewalLoop(leaseType, taskThread));

                try {
                    while (!Thread.currentThread().isInterrupted()) {
                        Duration delay = randomDelay(minDelay, maxDelay);
                        Thread.sleep(delay);
                        try {
                            task.run();
                        } catch (Exception _) {}
                    }
                } finally {
                    renewalThread.interrupt();
                    leaseService.release(leaseType);
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void runRenewalLoop(LeaseType leaseType, Thread taskThread) {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(RENEW_INTERVAL);

                if (!leaseService.renew(leaseType)) {
                    taskThread.interrupt();
                    return;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void acquireWithBackoff(LeaseType leaseType) throws InterruptedException {
        Duration backoff = BASE_BACKOFF;

        while (!leaseService.tryAcquire(leaseType)) {
            long jitterMs = ThreadLocalRandom.current().nextLong(500);
            Duration sleepTime = backoff.plusMillis(jitterMs);

            Thread.sleep(sleepTime);

            backoff = backoff.multipliedBy(2);
            if (backoff.compareTo(MAX_BACKOFF) > 0) {
                backoff = MAX_BACKOFF;
            }
        }
    }

    private Duration randomDelay(Duration minDelay, Duration maxDelay) {
        long randomMs = ThreadLocalRandom.current().nextLong(minDelay.toMillis(), maxDelay.toMillis());
        return Duration.ofMillis(randomMs);
    }
}