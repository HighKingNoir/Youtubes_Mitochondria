package com.athena.DTO;

public record AdminDashboardToDoRecord(
        Long failedLogCount,
        Long channelRequestCount,
        Long reportedContentCount
) {
}
