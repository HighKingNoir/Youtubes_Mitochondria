package com.athena.DTO;

import com.athena.Modal.Content.Content;

import java.math.BigDecimal;
import java.util.List;

public record DashboardChangesRecord(
        BigDecimal manaThisWeek,
        BigDecimal manaPercentageChange,
        BigDecimal hypeThisWeek,
        BigDecimal hypePercentageChange,
        Long videosThisWeek,
        BigDecimal videoPercentageChange,
        List<Content> getTop5Videos,
        List<Content> getUpcomingVideos
) {
}
