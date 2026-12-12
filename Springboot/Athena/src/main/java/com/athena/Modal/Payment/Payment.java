package com.athena.Modal.Payment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document()
@CompoundIndex(name = "buyerId_contentId_idx", def = "{'buyerId': 1, 'contentId': 1}")
public class Payment {

    @Id
    //The paymentID
    private String paymentId;

    //The ID of the content being purchased
    private String contentId;

    private String buyerId;

    private Instant paymentDate;

    //The amount of polygon mana used to purchase
    private BigDecimal manaAmount;

    //The dollar equivalent to the amount of mana sent
    private BigDecimal dollarAmount;

    //The date at which the refund was submitted
    private Instant refundDate;

    private BigDecimal manaToCreator;

    //Distinguishes whether the content is a RefundedPurchase, PendingPurchase, Purchased, or Deleted
    private PaymentEnum status;

    //Transaction receipt
    private String transactionHash;

    private PurchaseType purchaseType;
}
