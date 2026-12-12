package com.athena.DTO;

import java.math.BigInteger;

public record GasFees(BigInteger maxFeePerGas, BigInteger maxPriorityFeePerGas) {}