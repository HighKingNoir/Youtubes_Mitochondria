package com.athena.Services;



import com.athena.DTO.TaskResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.*;


@Slf4j
@Service
public class SemaphoreService {

    private final Semaphore sharedSemaphore = new Semaphore(15);

    public void runIndividualBatch(int permits, List<Runnable> tasks) {
        executeFireAndForget(new Semaphore(permits), tasks);
    }

    public void runSharedBatch(List<Runnable> tasks) {
        executeFireAndForget(sharedSemaphore, tasks);
    }

    public <T> TaskResult<T> runIndividuallyStructuredBatch(int permits, List<Callable<T>> tasks) {
        return executeStructured(new Semaphore(permits), tasks);
    }

    public <T> TaskResult<T> runSharedStructuredBatch(List<Callable<T>> tasks) {
        return executeStructured(sharedSemaphore, tasks);
    }

    private void executeFireAndForget(Semaphore semaphore, List<Runnable> tasks) {
        if (tasks == null || tasks.isEmpty()) return;

        Thread.startVirtualThread(() -> {
            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                for (var task : tasks) {
                    try {
                        semaphore.acquire();
                        executor.submit(() -> {
                            try {
                                task.run();
                            } finally {
                                semaphore.release();
                            }
                        });
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        });
    }

    private <T> TaskResult<T> executeStructured(Semaphore semaphore, List<Callable<T>> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return new TaskResult<>(List.of(), List.of());
        }

        var successes = new ConcurrentLinkedQueue<T>();
        var failures = new ConcurrentLinkedQueue<Throwable>();

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (var task : tasks) {
                try {
                    semaphore.acquire();
                    executor.submit(() -> {
                        try {
                            successes.add(task.call());
                        } catch (Exception e) {
                            failures.add(e);
                        } finally {
                            semaphore.release();
                        }
                    });
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    failures.add(e);
                    break;
                }
            }
        }

        return new TaskResult<>(List.copyOf(successes), List.copyOf(failures));
    }
}
