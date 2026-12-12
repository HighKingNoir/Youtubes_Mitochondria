package com.athena.Modal.Content;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Buyer {
    private String buyerId;
    private BigDecimal manaAmount;
}
