package com.athena.DTO;

import lombok.Builder;

@Builder
public record BidCancelledRecord(
        ReturnManaRecord returnManaRecord,
        String transactionHash
) {
}
