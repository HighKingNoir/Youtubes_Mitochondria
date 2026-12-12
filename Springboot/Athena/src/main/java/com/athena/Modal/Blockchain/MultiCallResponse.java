package com.athena.Modal.Blockchain;


import lombok.Builder;


@Builder
public record MultiCallResponse(
        ContractTransactionReceipt contractTransactionReceipt,
        Integer transactionCount
) {

}
