package com.athena.DTO;

import java.math.BigDecimal;

public record AdminDashboardChangesRecord(
        BigDecimal manaThisMonth,
        BigDecimal manaPercentageChange,
        Long videosThisMonth,
        BigDecimal videoPercentageChange,
        Long totalActiveVideos,
        Long usersThisMonth,
        BigDecimal userPercentageChange,
        Long totalUsers,
        Long channelsThisMonth,
        BigDecimal channelPercentageChange,
        Long totalActiveChannels,
        Integer transactionCountThisMonth,
        BigDecimal transactionCountPercentageChange,
        Long totalTransactions
) {
}
