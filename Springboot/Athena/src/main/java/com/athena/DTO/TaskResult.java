package com.athena.DTO;

import java.util.List;

public record TaskResult<T>(List<T> successes, List<Throwable> failures) {
    public boolean hasFailures() {
        return !failures.isEmpty();
    }
}
