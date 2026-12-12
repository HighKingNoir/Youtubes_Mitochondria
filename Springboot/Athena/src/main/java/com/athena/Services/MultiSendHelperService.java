package com.athena.Services;


import com.athena.DTO.GasFees;
import com.athena.Exception.SivantisException;
import com.athena.Modal.Blockchain.*;
import com.athena.SmartContracts.InterfaceService.InterfaceService;
import com.athena.SmartContracts.MultiSendCallOnly.MultiSendCallOnly;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.web3j.abi.FunctionEncoder;
import org.web3j.abi.datatypes.*;
import org.web3j.crypto.Credentials;
import org.web3j.crypto.RawTransaction;
import org.web3j.crypto.TransactionEncoder;
import org.web3j.protocol.core.methods.response.EthSendTransaction;
import org.web3j.protocol.core.methods.response.TransactionReceipt;
import org.web3j.protocol.exceptions.TransactionException;
import org.web3j.tx.gas.StaticGasProvider;
import org.web3j.tx.response.PollingTransactionReceiptProcessor;
import org.web3j.utils.Numeric;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class MultiSendHelperService {

    @Value("${contract.multiSend.address}")
    private String multiSendAddress;

    @Value("${contract.interface.address}")
    private String interfaceModuleAddress;

    @Value("${spring.profiles.active:dev}")
    private String environment;

    private final Web3JService web3JService;
    private final NonceService nonceService;
    private final GasFeesService gasFeesService;
    private final GasLimitService gasLimitService;
    private final CredentialsService credentialsService;

    public final BigInteger baseGas = BigInteger.valueOf(250000L);
    public final BigInteger GAS_LIMIT = BigInteger.valueOf(10000000L);

    public byte[] buildCall(
            BigInteger value,
            Function callFunction
    ) {
        byte operation = 0x00; // CALL
        byte[] to = Numeric.hexStringToByteArray(interfaceModuleAddress);
        byte[] paddedTo = Arrays.copyOfRange(to, 0, 20);
        byte[] val = Numeric.toBytesPadded(value, 32);
        byte[] data = Numeric.hexStringToByteArray(FunctionEncoder.encode(callFunction));
        byte[] dataLen = Numeric.toBytesPadded(BigInteger.valueOf(data.length), 32);

        ByteBuffer buffer = ByteBuffer.allocate(1 + 20 + 32 + 32 + data.length);
        buffer.put(operation);
        buffer.put(paddedTo);
        buffer.put(val);
        buffer.put(dataLen);
        buffer.put(data);
        return buffer.array();
    }


    public ContractTransactionReceipt sendServerBatchCallTransaction(
            List<ContractFunctionDetails> contractFunctionDetails,
            ContractFunctionEnum contractFunctionEnum,
            Boolean isResolve
    ) {
        BigInteger estimatedGasLimit = baseGas.add(gasLimitService.getGasLimit(
                contractFunctionEnum,
                contractFunctionDetails.size()
        ));
        if (isResolve) {
            estimatedGasLimit = estimatedGasLimit.multiply(BigInteger.valueOf(13)).divide(BigInteger.valueOf(10));
        }

        GasFees gasFees = gasFeesService.getGasFees(web3JService.web3j);
        Credentials credentials = getCredentials();
        var interfaceService = InterfaceService.load(
                interfaceModuleAddress, web3JService.web3j, credentials, new StaticGasProvider(gasFees.maxFeePerGas(), estimatedGasLimit)
        );
        String encodedFunctionData = getEncodedFunctionData(interfaceService, contractFunctionDetails, contractFunctionEnum);

        BigInteger nonce = nonceService.getNextNonce(credentials.getAddress());
        if (nonce == null) {
            return ContractTransactionReceipt.builder()
                    .contractStatusEnum(ContractStatusEnum.Error)
                    .revertReason("Recovery failed: nonce record still null after reset")
                    .build();
        }

        long chainId = "dev".equals(environment) ? 31337L : 137L;

        RawTransaction rawTransaction = RawTransaction.createTransaction(
                chainId,
                nonce,
                estimatedGasLimit,
                interfaceModuleAddress,
                BigInteger.ZERO,
                encodedFunctionData,
                gasFees.maxPriorityFeePerGas(),
                gasFees.maxFeePerGas()
        );

        byte[] signedMessage = TransactionEncoder.signMessage(rawTransaction, credentials);
        String hexValue = Numeric.toHexString(signedMessage);

        EthSendTransaction ethSendTx;
        try {
            ethSendTx = web3JService.web3j.ethSendRawTransaction(hexValue).send();
        } catch (IOException e) {
            nonceService.resetNonceFromChain(credentials.getAddress());
            return ContractTransactionReceipt.builder()
                    .contractStatusEnum(ContractStatusEnum.Error)
                    .revertReason(e.getMessage() != null ? e.getMessage() : "IOException during broadcast")
                    .build();
        }

        if (ethSendTx.hasError()) {
            nonceService.resetNonceFromChain(credentials.getAddress());
            String errorMsg = ethSendTx.getError() != null ? ethSendTx.getError().getMessage() : "Transaction rejected by node";

            return ContractTransactionReceipt.builder()
                    .transactionHash(ethSendTx.getTransactionHash())
                    .contractStatusEnum(ContractStatusEnum.Error)
                    .revertReason(errorMsg)
                    .build();
        }

        String txHash = ethSendTx.getTransactionHash();
        PollingTransactionReceiptProcessor processor = new PollingTransactionReceiptProcessor(web3JService.web3j, 1500, 60);
        try {
            TransactionReceipt confirmedReceipt = processor.waitForTransactionReceipt(txHash);
            if (!confirmedReceipt.isStatusOK()) {
                return ContractTransactionReceipt.builder()
                        .transactionHash(txHash)
                        .contractStatusEnum(ContractStatusEnum.Error)
                        .revertReason(confirmedReceipt.getRevertReason() != null ? confirmedReceipt.getRevertReason() : "Transaction reverted on-chain (status 0x0)")
                        .gasUsed(confirmedReceipt.getGasUsed() != null ? new BigDecimal(confirmedReceipt.getGasUsed()) : null)
                        .build();
            }

            return ContractTransactionReceipt.builder()
                    .transactionHash(confirmedReceipt.getTransactionHash())
                    .contractStatusEnum(ContractStatusEnum.Completed)
                    .gasUsed(confirmedReceipt.getGasUsed() != null ? new BigDecimal(confirmedReceipt.getGasUsed()) : null)
                    .build();
        } catch (IOException | TransactionException e) {
            return ContractTransactionReceipt.builder()
                    .transactionHash(txHash)
                    .contractStatusEnum(ContractStatusEnum.Error)
                    .revertReason(e.getMessage() != null ? e.getMessage() : "Polling failed or timed out")
                    .build();
        }
    }

    private String getEncodedFunctionData(InterfaceService interfaceService, List<ContractFunctionDetails> contractFunctionDetails, ContractFunctionEnum contractFunctionEnum) {
        String encodedFunctionData;
        switch (contractFunctionEnum) {
            case SendWeeklyMana -> encodedFunctionData = interfaceService.sendWeeklyMana(
                    contractFunctionDetails.stream().map(ContractFunctionDetails::userID).toList()
            ).encodeFunctionCall();
            case SendMana -> encodedFunctionData = interfaceService.sendMana(
                    contractFunctionDetails.stream().map(ContractFunctionDetails::contentID).toList()
            ).encodeFunctionCall();
            case IncreaseCreatorRank -> encodedFunctionData = interfaceService.increaseCreatorRanks(
                    contractFunctionDetails.stream().map(ContractFunctionDetails::userID).toList()
            ).encodeFunctionCall();
            case SetAuctionToNotPurchasable -> encodedFunctionData = interfaceService.setAuctionToNotPurchasable(
                    contractFunctionDetails.stream().map(ContractFunctionDetails::contentID).toList()
            ).encodeFunctionCall();
            case WatchNowPayLaterPayment -> {
                List<InterfaceService.PaymentPlanCredentials> paymentPlanCredentials = new ArrayList<>();
                for (ContractFunctionDetails contractFunctionDetail: contractFunctionDetails){
                    paymentPlanCredentials.add(new InterfaceService.PaymentPlanCredentials(contractFunctionDetail.channelId(), contractFunctionDetail.contentID()));
                }
                encodedFunctionData = interfaceService.watchNowPayLaterPayments(paymentPlanCredentials).encodeFunctionCall();
            }
            case PayForContent -> {
                List<InterfaceService.PaymentRequest> _requests = new ArrayList<>();
                for (ContractFunctionDetails contractFunctionDetail: contractFunctionDetails){
                    _requests.add(new InterfaceService.PaymentRequest(
                            contractFunctionDetail.channelId(),
                            contractFunctionDetail.userID(),
                            contractFunctionDetail.contentID(),
                            new BigDecimal(contractFunctionDetail.contentPricePerPerson())
                                    .setScale(8, RoundingMode.HALF_UP)
                                    .movePointRight(8)
                                    .toBigInteger()
                    ));
                }
                encodedFunctionData = interfaceService.payForContent(_requests).encodeFunctionCall();
            }
            case WatchNowPayLater -> {
                List<InterfaceService.WatchNowPayLaterRequest> _requests = new ArrayList<>();
                for (ContractFunctionDetails contractFunctionDetail: contractFunctionDetails){
                    _requests.add(new InterfaceService.WatchNowPayLaterRequest(
                            contractFunctionDetail.channelId(),
                            contractFunctionDetail.userID(),
                            contractFunctionDetail.contentID(),
                            new BigDecimal(contractFunctionDetail.contentPricePerPerson())
                                    .setScale(8, RoundingMode.HALF_UP)
                                    .movePointRight(8)
                                    .toBigInteger(),
                            BigInteger.valueOf(contractFunctionDetail.paymentIncrements())
                    ));
                }
                encodedFunctionData = interfaceService.watchNowPayLater(_requests).encodeFunctionCall();
            }
            case UpdateAverageWeeklyViewers -> {
                List<InterfaceService.ViewerUpdate> _updates = new ArrayList<>();
                for (ContractFunctionDetails contractFunctionDetail: contractFunctionDetails){
                    _updates.add(new InterfaceService.ViewerUpdate(
                            contractFunctionDetail.channelId(),
                            BigInteger.valueOf(contractFunctionDetail.newAverageWeeklyViewers())
                    ));
                }
                encodedFunctionData = interfaceService.updateAverageWeeklyViewers(_updates).encodeFunctionCall();
            }
            case UpdatePersonalWallet -> {
                List<InterfaceService.WalletUpdate> _updates = new ArrayList<>();
                for (ContractFunctionDetails contractFunctionDetail: contractFunctionDetails){
                    _updates.add(new InterfaceService.WalletUpdate(
                            contractFunctionDetail.userID(),
                            contractFunctionDetail.newPersonalWallet()
                    ));
                }
                encodedFunctionData = interfaceService.updatePersonalWallets(_updates).encodeFunctionCall();
            }
            case SendRefundPayment -> {
                List<InterfaceService.RefundRequest> _refundRequests = new ArrayList<>();
                for (ContractFunctionDetails contractFunctionDetail: contractFunctionDetails){
                    _refundRequests.add(new InterfaceService.RefundRequest(
                            contractFunctionDetail.userID(),
                            contractFunctionDetail.contentID(),
                            contractFunctionDetail.channelId()
                    ));
                }
                encodedFunctionData = interfaceService.sendRefundPayments(_refundRequests).encodeFunctionCall();
            }
            case SendWatchNowPayLaterRefundPayment -> {
                List<InterfaceService.RefundRequest> _refundRequests = new ArrayList<>();
                for (ContractFunctionDetails contractFunctionDetail: contractFunctionDetails){
                    _refundRequests.add(new InterfaceService.RefundRequest(
                            contractFunctionDetail.userID(),
                            contractFunctionDetail.contentID(),
                            contractFunctionDetail.channelId()
                    ));
                }
                encodedFunctionData = interfaceService.sendWatchNowPayLaterRefundPayments(_refundRequests).encodeFunctionCall();
            }
            case null, default -> throw new SivantisException("Invalid Contract Function Enum: " + contractFunctionDetails);
        }

        return encodedFunctionData;
    }

    public ContractTransactionReceipt sendServerBatchReturnBidsCallTransaction(
            List<InterfaceService.ReturnBidsRequest> returnBidsRequests,
            Boolean isResolve
    ) {
        BigInteger estimatedGasLimit = baseGas;
        for (InterfaceService.ReturnBidsRequest returnBidsRequest: returnBidsRequests){
            estimatedGasLimit = estimatedGasLimit.add(gasLimitService.getGasLimit(
                    ContractFunctionEnum.ReturnBids,
                    returnBidsRequest.userIds.size()
            ));
        }
        if (isResolve) {
            estimatedGasLimit = estimatedGasLimit.multiply(BigInteger.valueOf(13)).divide(BigInteger.valueOf(10));
        }

        GasFees gasFees = gasFeesService.getGasFees(web3JService.web3j);
        Credentials credentials = getCredentials();
        var interfaceService = InterfaceService.load(
                interfaceModuleAddress, web3JService.web3j, credentials, new StaticGasProvider(gasFees.maxFeePerGas(), estimatedGasLimit)
        );
        String encodedFunctionData = interfaceService.returnBids(returnBidsRequests).encodeFunctionCall();

        BigInteger nonce = nonceService.getNextNonce(credentials.getAddress());
        if (nonce == null) {
            return ContractTransactionReceipt.builder()
                    .contractStatusEnum(ContractStatusEnum.Error)
                    .revertReason("Recovery failed: nonce record still null after reset")
                    .build();
        }

        long chainId = "dev".equals(environment) ? 31337L : 137L;

        RawTransaction rawTransaction = RawTransaction.createTransaction(
                chainId,
                nonce,
                estimatedGasLimit,
                interfaceModuleAddress,
                BigInteger.ZERO,
                encodedFunctionData,
                gasFees.maxPriorityFeePerGas(),
                gasFees.maxFeePerGas()
        );

        byte[] signedMessage = TransactionEncoder.signMessage(rawTransaction, credentials);
        String hexValue = Numeric.toHexString(signedMessage);

        EthSendTransaction ethSendTx;
        try {
            ethSendTx = web3JService.web3j.ethSendRawTransaction(hexValue).send();
        } catch (IOException e) {
            nonceService.resetNonceFromChain(credentials.getAddress());
            return ContractTransactionReceipt.builder()
                    .contractStatusEnum(ContractStatusEnum.Error)
                    .revertReason(e.getMessage() != null ? e.getMessage() : "IOException during broadcast")
                    .build();
        }

        if (ethSendTx.hasError()) {
            nonceService.resetNonceFromChain(credentials.getAddress());
            String errorMsg = ethSendTx.getError() != null ? ethSendTx.getError().getMessage() : "Transaction rejected by node";

            return ContractTransactionReceipt.builder()
                    .transactionHash(ethSendTx.getTransactionHash())
                    .contractStatusEnum(ContractStatusEnum.Error)
                    .revertReason(errorMsg)
                    .build();
        }

        String txHash = ethSendTx.getTransactionHash();
        PollingTransactionReceiptProcessor processor = new PollingTransactionReceiptProcessor(web3JService.web3j, 1500, 60);
        try {
            TransactionReceipt confirmedReceipt = processor.waitForTransactionReceipt(txHash);
            if (!confirmedReceipt.isStatusOK()) {
                return ContractTransactionReceipt.builder()
                        .transactionHash(txHash)
                        .contractStatusEnum(ContractStatusEnum.Error)
                        .revertReason(confirmedReceipt.getRevertReason() != null ? confirmedReceipt.getRevertReason() : "Transaction reverted on-chain (status 0x0)")
                        .gasUsed(confirmedReceipt.getGasUsed() != null ? new BigDecimal(confirmedReceipt.getGasUsed()) : null)
                        .build();
            }

            return ContractTransactionReceipt.builder()
                    .transactionHash(confirmedReceipt.getTransactionHash())
                    .contractStatusEnum(ContractStatusEnum.Completed)
                    .gasUsed(confirmedReceipt.getGasUsed() != null ? new BigDecimal(confirmedReceipt.getGasUsed()) : null)
                    .build();
        } catch (IOException | TransactionException e) {
            return ContractTransactionReceipt.builder()
                    .transactionHash(txHash)
                    .contractStatusEnum(ContractStatusEnum.Error)
                    .revertReason(e.getMessage() != null ? e.getMessage() : "Polling failed or timed out")
                    .build();
        }
    }

    public ContractTransactionReceipt executeMultiCall(
            Credentials credentials,
            GasFees gasFees,
            BigInteger gasLimit,
            List<byte[]> transactions
    ){
        String address = credentials.getAddress();

        int totalLength = transactions.stream().mapToInt(tx -> tx.length).sum();
        byte[] payload = new byte[totalLength];
        int offset = 0;
        for (byte[] tx : transactions) {
            System.arraycopy(tx, 0, payload, offset, tx.length);
            offset += tx.length;
        }

        var multiSendContract = MultiSendCallOnly.load(
                multiSendAddress, web3JService.web3j, credentials, new StaticGasProvider(gasFees.maxFeePerGas(), gasLimit)
        );
        String encodedFunctionData = multiSendContract.multiSend(payload, BigInteger.ZERO).encodeFunctionCall();

        BigInteger nonce = nonceService.getNextNonce(address);
        if (nonce == null) {
            return ContractTransactionReceipt.builder()
                    .contractStatusEnum(ContractStatusEnum.Error)
                    .revertReason("Recovery failed: nonce record still null after reset")
                    .build();
        }

        long chainId = "dev".equals(environment) ? 31337L : 137L;

        RawTransaction rawTransaction = RawTransaction.createTransaction(
                chainId,
                nonce,
                gasLimit,
                multiSendAddress,
                BigInteger.ZERO,
                encodedFunctionData,
                gasFees.maxPriorityFeePerGas(),
                gasFees.maxFeePerGas()
        );
        byte[] signedMessage = TransactionEncoder.signMessage(rawTransaction, credentials);
        String hexValue = Numeric.toHexString(signedMessage);

        EthSendTransaction ethSendTx;
        try {
            ethSendTx = web3JService.web3j.ethSendRawTransaction(hexValue).send();
        } catch (IOException e) {
            nonceService.resetNonceFromChain(address);
            return ContractTransactionReceipt.builder()
                    .contractStatusEnum(ContractStatusEnum.Error)
                    .revertReason(e.getMessage() != null ? e.getMessage() : "IOException during broadcast")
                    .build();
        }

        if (ethSendTx.hasError()) {
            nonceService.resetNonceFromChain(address);
            String errorMsg = ethSendTx.getError() != null ? ethSendTx.getError().getMessage() : "Transaction rejected by node";

            return ContractTransactionReceipt.builder()
                    .transactionHash(ethSendTx.getTransactionHash())
                    .contractStatusEnum(ContractStatusEnum.Error)
                    .revertReason(errorMsg)
                    .build();
        }

        String txHash = ethSendTx.getTransactionHash();
        PollingTransactionReceiptProcessor processor = new PollingTransactionReceiptProcessor(web3JService.web3j, 1500, 60);
        try {
            TransactionReceipt confirmedReceipt = processor.waitForTransactionReceipt(txHash);

            if (!confirmedReceipt.isStatusOK()) {
                return ContractTransactionReceipt.builder()
                        .transactionHash(txHash)
                        .contractStatusEnum(ContractStatusEnum.Error)
                        .revertReason(confirmedReceipt.getRevertReason() != null ? confirmedReceipt.getRevertReason() : "Transaction reverted on-chain (status 0x0)")
                        .gasUsed(confirmedReceipt.getGasUsed() != null ? new BigDecimal(confirmedReceipt.getGasUsed()) : null)
                        .build();
            }

            return ContractTransactionReceipt.builder()
                    .transactionHash(confirmedReceipt.getTransactionHash())
                    .contractStatusEnum(ContractStatusEnum.Completed)
                    .gasUsed(confirmedReceipt.getGasUsed() != null ? new BigDecimal(confirmedReceipt.getGasUsed()) : null)
                    .build();
        } catch (IOException | TransactionException e) {
            return ContractTransactionReceipt.builder()
                    .transactionHash(txHash)
                    .contractStatusEnum(ContractStatusEnum.Error)
                    .revertReason(e.getMessage() != null ? e.getMessage() : "Polling failed or timed out")
                    .build();
        }
    }

    public org.web3j.crypto.Credentials getCredentials(){
        return credentialsService.getCredentials();
    }


}