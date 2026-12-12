package com.athena.DTO;

import com.athena.Modal.Content.Content;

import java.util.Map;

public record PurchasePageResponse(
        Content content,
        Map<String, String> buyerMapping
) {
}
