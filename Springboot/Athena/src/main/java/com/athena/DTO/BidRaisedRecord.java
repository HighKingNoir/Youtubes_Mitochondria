package com.athena.DTO;

public record BidRaisedRecord(
        String userId,
        String transactionHash,
        String dollarAmount,
        String manaEtherValue,
        String contentId
) {
}
