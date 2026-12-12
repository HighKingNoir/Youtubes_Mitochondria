package com.athena.Modal.Blockchain;


import lombok.Builder;
import org.web3j.abi.datatypes.Int;

import java.math.BigDecimal;


@Builder
public record ContractFunctionDetails(
        String contentID,
        String userID,
        String channelId,
        String channelOwnerId,
        ContractFunctionEnum contractFunctionEnum,
        BigDecimal manaAmount,
        Double contentPricePerPerson,
        Integer paymentIncrements,
        Long newAverageWeeklyViewers,
        String newPersonalWallet
) {

}
