package com.athena.Services;

import com.athena.DTO.GasFees;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.methods.response.EthBlock;

import java.io.IOException;
import java.math.BigInteger;

@Service
@Slf4j
@RequiredArgsConstructor
public class GasFeesService {

    public GasFees getGasFees(Web3j web3j) {
        BigInteger fallbackPriorityFee = BigInteger.valueOf(30_000_000_000L);
        BigInteger fallbackMaxFee = BigInteger.valueOf(80_000_000_000L);

        try {
            EthBlock latestBlock = web3j.ethGetBlockByNumber(DefaultBlockParameterName.LATEST, false).send();
            BigInteger baseFee = latestBlock.getBlock().getBaseFeePerGas();

            if (baseFee == null) {
                return new GasFees(fallbackMaxFee, fallbackPriorityFee);
            }

            BigInteger priorityFee;
            try {
                BigInteger suggestedTip = web3j.ethMaxPriorityFeePerGas().send().getMaxPriorityFeePerGas();
                priorityFee = suggestedTip.max(fallbackPriorityFee);
            } catch (Exception e) {
                priorityFee = fallbackPriorityFee;
            }

            BigInteger maxFee = baseFee.multiply(BigInteger.valueOf(11)).divide(BigInteger.valueOf(10)).add(priorityFee);
            return new GasFees(maxFee, priorityFee);
        } catch (IOException e) {
            return new GasFees(fallbackMaxFee, fallbackPriorityFee);
        }
    }
}
