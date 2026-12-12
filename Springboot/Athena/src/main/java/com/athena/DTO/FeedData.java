package com.athena.DTO;

import java.math.BigDecimal;

public record FeedData(
        String feedType,
        String activeDate,
        BigDecimal hypeValue,
        String releaseDate
) {
}
