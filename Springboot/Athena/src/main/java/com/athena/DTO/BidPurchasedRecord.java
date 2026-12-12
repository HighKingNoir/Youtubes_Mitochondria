package com.athena.DTO;

import com.athena.Modal.Payment.Payment;

public record BidPurchasedRecord(
        String userId,
        Payment payment
) {
}
