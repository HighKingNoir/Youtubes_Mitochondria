package com.athena.DTO;

import com.athena.Modal.Content.Content;
import com.athena.Modal.Payment.Payment;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class PaymentWithContent extends Payment {
    private Content contentData;
}
