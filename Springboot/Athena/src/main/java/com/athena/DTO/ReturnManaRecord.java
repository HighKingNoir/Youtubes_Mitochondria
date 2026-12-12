package com.athena.DTO;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record ReturnManaRecord(
        String userID,
        String contentId,
        String channelId,
        BigDecimal manaAmount
) {}