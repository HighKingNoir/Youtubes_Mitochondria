package com.athena.DTO;

import lombok.Builder;

@Builder
public record PassRecord(
        String userId,
        String transactionHash
) {
}
