package com.athena.SmartContracts.MultiSendCallOnly;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.web3j.abi.TypeReference;
import org.web3j.abi.datatypes.Bool;
import org.web3j.abi.datatypes.Function;
import org.web3j.abi.datatypes.Type;
import org.web3j.crypto.Credentials;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.RemoteCall;
import org.web3j.protocol.core.RemoteFunctionCall;
import org.web3j.protocol.core.methods.response.TransactionReceipt;
import org.web3j.tx.Contract;
import org.web3j.tx.TransactionManager;
import org.web3j.tx.gas.ContractGasProvider;

/**
 * <p>Auto generated code.
 * <p><strong>Do not modify!</strong>
 * <p>Please use the <a href="https://docs.web3j.io/command_line.html">web3j command line tools</a>,
 * or the org.web3j.codegen.SolidityFunctionWrapperGenerator in the 
 * <a href="https://github.com/LFDT-web3j/web3j/tree/main/codegen">codegen module</a> to update.
 *
 * <p>Generated with web3j version 1.7.0.
 */
@SuppressWarnings("rawtypes")
public class MultiSendCallOnly extends Contract {
    public static final String BINARY = "60a0604052348015600e575f5ffd5b50336080526080516104b46100325f395f818161014f01526101ba01526104b45ff3fe60806040526004361061003e575f3560e01c806342f1181e1461004257806370712939146100635780638d80ff0a14610082578063f19e207e14610095575b5f5ffd5b34801561004d575f5ffd5b5061006161005c366004610340565b6100d7565b005b34801561006e575f5ffd5b5061006161007d366004610340565b6101af565b610061610090366004610381565b610277565b3480156100a0575f5ffd5b506100c36100af366004610340565b5f6020819052908152604090205460ff1681565b604051901515815260200160405180910390f35b6001600160a01b0381165f9081526020819052604090205460ff16156101445760405162461bcd60e51b815260206004820152601a60248201527f4164647265737320616c726561647920617574686f72697a656400000000000060448201526064015b60405180910390fd5b336001600160a01b037f0000000000000000000000000000000000000000000000000000000000000000161461018c5760405162461bcd60e51b815260040161013b90610434565b6001600160a01b03165f908152602081905260409020805460ff19166001179055565b336001600160a01b037f000000000000000000000000000000000000000000000000000000000000000016146101f75760405162461bcd60e51b815260040161013b90610434565b6001600160a01b0381165f9081526020819052604090205460ff166102575760405162461bcd60e51b81526020600482015260166024820152751059191c995cdcc81b9bdd08185d5d1a1bdc9a5e995960521b604482015260640161013b565b6001600160a01b03165f908152602081905260409020805460ff19169055565b335f9081526020819052604090205460ff166102cb5760405162461bcd60e51b8152602060048201526013602482015272556e617574686f72697a65642041636365737360681b604482015260640161013b565b805160205b8181101561033b578083015160f81c6001820184015160601c60158301850151603584018601516055850187015f855f8114610313576001811461003e5761031e565b5f5f8585888a5af191505b5080610328575f5ffd5b50508060550185019450505050506102d0565b505050565b5f60208284031215610350575f5ffd5b81356001600160a01b0381168114610366575f5ffd5b9392505050565b634e487b7160e01b5f52604160045260245ffd5b5f60208284031215610391575f5ffd5b813567ffffffffffffffff8111156103a7575f5ffd5b8201601f810184136103b7575f5ffd5b803567ffffffffffffffff8111156103d1576103d161036d565b604051601f8201601f19908116603f0116810167ffffffffffffffff811182821017156104005761040061036d565b604052818152828201602001861015610417575f5ffd5b816020840160208301375f91810160200191909152949350505050565b6020808252602a908201527f43616c6c6572206d7573742062652066726f6d20596f75547562652057616c6c6040820152696574206164647265737360b01b60608201526080019056fea2646970667358221220a14402c982ca8169dc1137231e7d98d017ebe290080f334a784d2841c24a757d64736f6c63430008230033";

    private static String librariesLinkedBinary;

    public static final String FUNC_ADDAUTHORIZEDADDRESS = "addAuthorizedAddress";

    public static final String FUNC_AUTHORIZEDADDRESSES = "authorizedAddresses";

    public static final String FUNC_MULTISEND = "multiSend";

    public static final String FUNC_REMOVEAUTHORIZEDADDRESS = "removeAuthorizedAddress";

    protected MultiSendCallOnly(String contractAddress, Web3j web3j, Credentials credentials,
            ContractGasProvider contractGasProvider) {
        super(BINARY, contractAddress, web3j, credentials, contractGasProvider);
    }

    protected MultiSendCallOnly(String contractAddress, Web3j web3j,
            TransactionManager transactionManager, ContractGasProvider contractGasProvider) {
        super(BINARY, contractAddress, web3j, transactionManager, contractGasProvider);
    }

    public RemoteFunctionCall<TransactionReceipt> addAuthorizedAddress(String newAddress) {
        final Function function = new Function(
                FUNC_ADDAUTHORIZEDADDRESS, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Address(160, newAddress)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<Boolean> authorizedAddresses(String param0) {
        final Function function = new Function(FUNC_AUTHORIZEDADDRESSES, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Address(160, param0)), 
                Arrays.<TypeReference<?>>asList(new TypeReference<Bool>() {}));
        return executeRemoteCallSingleValueReturn(function, Boolean.class);
    }

    public RemoteFunctionCall<TransactionReceipt> multiSend(byte[] transactions,
            BigInteger weiValue) {
        final Function function = new Function(
                FUNC_MULTISEND, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicBytes(transactions)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function, weiValue);
    }

    public RemoteFunctionCall<TransactionReceipt> removeAuthorizedAddress(
            String _authorizedAddresses) {
        final Function function = new Function(
                FUNC_REMOVEAUTHORIZEDADDRESS, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Address(160, _authorizedAddresses)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public static MultiSendCallOnly load(String contractAddress, Web3j web3j,
            Credentials credentials, ContractGasProvider contractGasProvider) {
        return new MultiSendCallOnly(contractAddress, web3j, credentials, contractGasProvider);
    }

    public static MultiSendCallOnly load(String contractAddress, Web3j web3j,
            TransactionManager transactionManager, ContractGasProvider contractGasProvider) {
        return new MultiSendCallOnly(contractAddress, web3j, transactionManager, contractGasProvider);
    }

    public static RemoteCall<MultiSendCallOnly> deploy(Web3j web3j, Credentials credentials,
            ContractGasProvider contractGasProvider) {
        return deployRemoteCall(MultiSendCallOnly.class, web3j, credentials, contractGasProvider, getDeploymentBinary(), "");
    }

    public static RemoteCall<MultiSendCallOnly> deploy(Web3j web3j,
            TransactionManager transactionManager, ContractGasProvider contractGasProvider) {
        return deployRemoteCall(MultiSendCallOnly.class, web3j, transactionManager, contractGasProvider, getDeploymentBinary(), "");
    }

    public static void linkLibraries(List<Contract.LinkReference> references) {
        librariesLinkedBinary = linkBinaryWithReferences(BINARY, references);
    }

    private static String getDeploymentBinary() {
        if (librariesLinkedBinary != null) {
            return librariesLinkedBinary;
        } else {
            return BINARY;
        }
    }
}
