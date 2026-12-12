package com.athena.Services;


import com.athena.DTO.GaslessTransactionRequest;
import com.athena.Exception.SivantisException;
import com.athena.SmartContracts.EIP7702BatchExecutor.EIP7702BatchExecutor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.web3j.abi.FunctionEncoder;
import org.web3j.abi.datatypes.Function;
import org.web3j.crypto.AuthorizationTuple;
import org.web3j.crypto.Credentials;
import org.web3j.crypto.RawTransaction;
import org.web3j.crypto.TransactionEncoder;
import org.web3j.protocol.core.methods.response.EthGasPrice;
import org.web3j.protocol.core.methods.response.EthSendTransaction;
import org.web3j.tx.gas.DefaultGasProvider;
import org.web3j.utils.Numeric;

import java.io.IOException;
import java.math.BigInteger;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class GaslessFunctionCallService {

    private static final String TRANSFER_METHOD_SELECTOR = "0xa9059cbb";

    private final JwtService jwtService;
    private final Web3JService web3JService;
    private final NonceService nonceService;
    private final PaymentService paymentService;
    private final MessageService messageService;
    private final ManaPriceService manaPriceService;
    private final CredentialsService credentialsService;

    @Value("${contract.auction.address}")
    private String auctionAddress;

    @Value("${contract.channel.address}")
    private String channelAddress;

    @Value("${private.key.company:}")
    private String privateKeyCompany;

    public String gaslessFundChannel(GaslessTransactionRequest request, String jwt) {
        // TODO: Enforce security validation rules for JWT tokens here

        return sendTransaction(request);
    }

    public String gaslessPlaceBid(GaslessTransactionRequest request, String Jwt){
        // TODO: Enforce security validation rules for JWT tokens here

        return sendTransaction(request);
    }

    public String gaslessRaiseBid(GaslessTransactionRequest request, String Jwt){
        // TODO: Enforce security validation rules for JWT tokens here

        return sendTransaction(request);
    }

    public String gaslessCancelBid(GaslessTransactionRequest request, String Jwt){
        // TODO: Enforce security validation rules for JWT tokens here

        return sendTransaction(request);
    }

    private String sendTransaction(GaslessTransactionRequest request)  {
        // 1. Map incoming DTO elements straight to your EIP7702BatchExecutor.Call structures
        List<EIP7702BatchExecutor.Call> callList = new ArrayList<>();
        for (GaslessTransactionRequest.CallDto callDto : request.getCalls()) {
            callList.add(new EIP7702BatchExecutor.Call(
                    callDto.getTo(),
                    new BigInteger(callDto.getValue()),
                    Numeric.hexStringToByteArray(callDto.getData())
            ));
        }

        BigInteger deadline = new BigInteger(request.getDeadline());
        byte[] signature = Numeric.hexStringToByteArray(request.getSignature());

        // 2. Fork logic based on authorization presence
        if (request.getAuthorization() != null) {
            log.info("First execution: Preparing Type 4 transaction containing EIP-7702 Authorization list.");

            // Encode function calldata manually using the schema names from your generated wrapper
            Function function = new Function(
                    EIP7702BatchExecutor.FUNC_EXECUTESPONSORED,
                    Arrays.asList(
                            new org.web3j.abi.datatypes.DynamicArray<>(EIP7702BatchExecutor.Call.class, callList),
                            new org.web3j.abi.datatypes.generated.Uint256(deadline),
                            new org.web3j.abi.datatypes.DynamicBytes(signature)
                    ),
                    Collections.emptyList()
            );
            String encodedFunctionData = FunctionEncoder.encode(function);

            return sendEip7702Transaction(request.getUserAddress(), encodedFunctionData, request.getAuthorization());
        } else {
            log.info("Subsequent execution: Sending standard EIP-1559 using contract wrapper directly.");
            return sendStandardEIP1559Transaction(request.getUserAddress(), callList, deadline, signature);
        }
    }

    private String sendStandardEIP1559Transaction(
            String userEoaAddress,
            List<EIP7702BatchExecutor.Call> calls,
            BigInteger deadline, byte[] signature
    )  {
        var web3j = web3JService.web3j;
        var relayer = credentialsService.getCredentials();
        DefaultGasProvider contractGasProvider = new DefaultGasProvider();
        BigInteger gasLimit = BigInteger.valueOf(500_000L);
        EIP7702BatchExecutor executorContract = EIP7702BatchExecutor.load(
                userEoaAddress,
                web3j,
                relayer,
                contractGasProvider
        );
        BigInteger nonce = nonceService.getNextNonce(relayer.getAddress());
        if(nonce == null){
            throw new RuntimeException("Recovery failed: nonce record still null after reset");
        }
        EthGasPrice ethGasPrice;
        try {
            ethGasPrice = web3j.ethGasPrice().send();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        BigInteger baseFee = ethGasPrice.getGasPrice();
        var encodedFunctionData = executorContract.executeSponsored(calls, deadline, signature, BigInteger.ZERO).encodeFunctionCall();
        RawTransaction rawTransaction = RawTransaction.createTransaction(
                nonce,
                baseFee,
                gasLimit,
                userEoaAddress,
                BigInteger.ZERO,
                encodedFunctionData
        );
        byte[] signedMessage = TransactionEncoder.signMessage(rawTransaction, relayer);
        String hexValue = Numeric.toHexString(signedMessage);
        EthSendTransaction ethSendTransaction;
        try {
            ethSendTransaction = web3j.ethSendRawTransaction(hexValue).send();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        if (ethSendTransaction.hasError()) {
            throw new RuntimeException("EIP-7702 Mempool rejection context: " + ethSendTransaction.getError().getMessage());
        }

        return ethSendTransaction.getTransactionHash();
    }

    /**
     * Constructs a formal Type 4 (0x04) EIP-7702 execution envelope containing authorization rules.
     */
    private String sendEip7702Transaction(
            String userEoaAddress,
            String encodedCalldata,
            GaslessTransactionRequest.AuthorizationDto authDto
    )  {

        var web3j = web3JService.web3j;
        var relayer = credentialsService.getCredentials();
        long chainId = Long.parseLong(authDto.getChainId());

        // Dynamic fee parsing definitions matching contemporary gas benchmarks
        EthGasPrice ethGasPrice;
        try {
            ethGasPrice = web3j.ethGasPrice().send();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        BigInteger baseFee = ethGasPrice.getGasPrice();
        BigInteger maxPriorityFeePerGas = BigInteger.valueOf(2_000_000_000L);
        BigInteger maxFeePerGas = baseFee.multiply(BigInteger.valueOf(2)).add(maxPriorityFeePerGas);
        BigInteger gasLimit = BigInteger.valueOf(500_000L);

        // Construct Web3j native authorization tuple mapping fields verified from the user's signature
        AuthorizationTuple authorizationTuple = new AuthorizationTuple(
                new BigInteger(authDto.getChainId()),
                authDto.getContractAddress(),
                new BigInteger(authDto.getNonce()),
                new BigInteger(authDto.getYParity()),
                Numeric.toBigInt(authDto.getR()),
                Numeric.toBigInt(authDto.getS())
        );

        BigInteger nonce = nonceService.getNextNonce(relayer.getAddress());
        if(nonce == null){
            throw new RuntimeException("Recovery failed: nonce record still null after reset");
        }

        // Initialize Web3j EIP-7702 Transaction structure type
        RawTransaction rawTransaction = RawTransaction.createTransaction(
                chainId,
                nonce,
                maxPriorityFeePerGas,
                maxFeePerGas,
                gasLimit,
                userEoaAddress,
                BigInteger.ZERO,
                encodedCalldata,
                Collections.emptyList(),
                Collections.singletonList(authorizationTuple)
        );

        // Sign the complete 0x04 transaction envelope using your backend wallet private key
        byte[] signedMessage = TransactionEncoder.signMessage(rawTransaction, relayer);
        String hexValue = Numeric.toHexString(signedMessage);

        // Transmit raw RLP sequence into execution client transaction pool structures
        EthSendTransaction ethSendTransaction;
        try {
            ethSendTransaction = web3j.ethSendRawTransaction(hexValue).send();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        if (ethSendTransaction.hasError()) {
            throw new RuntimeException("EIP-7702 Mempool rejection context: " + ethSendTransaction.getError().getMessage());
        }

        return ethSendTransaction.getTransactionHash();
    }

    private void validateRequest(GaslessTransactionRequest gaslessTransactionRequest, String jwt) {
        if(!gaslessTransactionRequest.getUserId().equals(jwtService.extractUserId(jwt))) throw new SivantisException("Mismatch userId");

        //TODO: validate calls


        long currentTimestampInSeconds = Instant.now().getEpochSecond();
        long txDeadline = Long.parseLong(gaslessTransactionRequest.getDeadline());

        if (currentTimestampInSeconds > txDeadline) {
            throw new IllegalArgumentException("Meta-transaction expired. Server time: "
                    + currentTimestampInSeconds + ", Deadline: " + txDeadline);
        }
    }

    private org.web3j.crypto.Credentials getCredentials(){
        return credentialsService.getCredentials();
    }



    private String getNoirelicAddress(){
        return privateKeyCompany != null && !privateKeyCompany.isEmpty() ? Credentials.create(privateKeyCompany).getAddress() : "0x5dd76AfEF498Fab393dC0115346B201033F6547C";
    }
}
