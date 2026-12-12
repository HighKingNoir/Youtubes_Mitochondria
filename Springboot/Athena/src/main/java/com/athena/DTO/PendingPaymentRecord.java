package com.athena.DTO;

import com.athena.Modal.Payment.Payment;

public record PendingPaymentRecord(Payment payment, String contentId) {
}
