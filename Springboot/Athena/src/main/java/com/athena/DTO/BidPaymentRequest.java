package com.athena.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.math.BigInteger;


@Builder
public record BidPaymentRequest(
        String userId,
        String contentID,
        BigInteger manaAmount,
        String transactionHash
) {

}
