package com.athena.Modal.Blockchain;

import lombok.Builder;
import java.math.BigDecimal;


@Builder
public record ContractTransactionReceipt(
        String transactionHash,
        BigDecimal gasUsed,
        String revertReason,
        ContractStatusEnum contractStatusEnum
) {

}
