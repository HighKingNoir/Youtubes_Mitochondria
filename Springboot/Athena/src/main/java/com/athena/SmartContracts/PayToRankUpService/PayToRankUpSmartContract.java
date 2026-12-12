package com.athena.SmartContracts.PayToRankUpService;

import io.reactivex.Flowable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.web3j.abi.EventEncoder;
import org.web3j.abi.FunctionEncoder;
import org.web3j.abi.TypeReference;
import org.web3j.abi.datatypes.Bool;
import org.web3j.abi.datatypes.CustomError;
import org.web3j.abi.datatypes.Event;
import org.web3j.abi.datatypes.Function;
import org.web3j.abi.datatypes.Type;
import org.web3j.abi.datatypes.Utf8String;
import org.web3j.crypto.Credentials;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.DefaultBlockParameter;
import org.web3j.protocol.core.RemoteCall;
import org.web3j.protocol.core.RemoteFunctionCall;
import org.web3j.protocol.core.methods.request.EthFilter;
import org.web3j.protocol.core.methods.response.BaseEventResponse;
import org.web3j.protocol.core.methods.response.Log;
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
public class PayToRankUpSmartContract extends Contract {
    public static final String BINARY = "60e060405273a1cbf3fe43bc3501e3fc4b573e822c70e76a751273ffffffffffffffffffffffffffffffffffffffff1660c09073ffffffffffffffffffffffffffffffffffffffff168152506270e2d260025534801561005d575f5ffd5b50604051610e36380380610e36833981810160405281019061007f91906101a1565b600161009d61009261011160201b60201c565b61013a60201b60201c565b5f01819055508073ffffffffffffffffffffffffffffffffffffffff1660808173ffffffffffffffffffffffffffffffffffffffff16815250503373ffffffffffffffffffffffffffffffffffffffff1660a08173ffffffffffffffffffffffffffffffffffffffff1681525050506101cc565b5f7f9b779b17422d0df92223018b32b4d1fa46e071723d6817e2486d003becc55f005f1b905090565b5f819050919050565b5f5ffd5b5f73ffffffffffffffffffffffffffffffffffffffff82169050919050565b5f61017082610147565b9050919050565b61018081610166565b811461018a575f5ffd5b50565b5f8151905061019b81610177565b92915050565b5f602082840312156101b6576101b5610143565b5b5f6101c38482850161018d565b91505092915050565b60805160a05160c051610c356102015f395f50505f818161023a015261046001525f81816101fd01526104230152610c355ff3fe608060405234801561000f575f5ffd5b506004361061004a575f3560e01c8063295bd7671461004e578063302abb521461007e5780638ac3fedb146100ae578063d1c8d410146100ca575b5f5ffd5b610068600480360381019061006391906107bd565b6100e6565b604051610075919061081e565b60405180910390f35b610098600480360381019061009391906107bd565b61011a565b6040516100a5919061081e565b60405180910390f35b6100c860048036038101906100c39190610894565b61014f565b005b6100e460048036038101906100df9190610894565b610376565b005b5f818051602081018201805184825260208301602085012081835280955050505050505f915054906101000a900460ff1681565b6001818051602081018201805184825260208301602085012081835280955050505050505f915054906101000a900460ff1681565b61015761059c565b6001828260405161016992919061090d565b90815260200160405180910390205f9054906101000a900460ff16156101c4576040517f08c379a00000000000000000000000000000000000000000000000000000000081526004016101bb9061097f565b60405180910390fd5b5f6101cd6105be565b90505f6506d23ad5f80090505f82670de0b6b3a7640000836101ef91906109d3565b6101f99190610a41565b90507f000000000000000000000000000000000000000000000000000000000000000073ffffffffffffffffffffffffffffffffffffffff166323b872dd337f0000000000000000000000000000000000000000000000000000000000000000846040518463ffffffff1660e01b815260040161027893929190610abf565b6020604051808303815f875af1158015610294573d5f5f3e3d5ffd5b505050506040513d601f19601f820116820180604052508101906102b89190610b1e565b6102f7576040517f08c379a00000000000000000000000000000000000000000000000000000000081526004016102ee90610b93565b60405180910390fd5b600180868660405161030a92919061090d565b90815260200160405180910390205f6101000a81548160ff0219169083151502179055507f96a849e9aad4b8c0c5844eb887d2f662b2b65c47a0632731f2e2d0ff467f56dd858560405161035f929190610bdd565b60405180910390a15050506103726105c7565b5050565b61037e61059c565b5f828260405161038f92919061090d565b90815260200160405180910390205f9054906101000a900460ff16156103ea576040517f08c379a00000000000000000000000000000000000000000000000000000000081526004016103e19061097f565b60405180910390fd5b5f6103f36105be565b90505f6516bcc41e900090505f82670de0b6b3a76400008361041591906109d3565b61041f9190610a41565b90507f000000000000000000000000000000000000000000000000000000000000000073ffffffffffffffffffffffffffffffffffffffff166323b872dd337f0000000000000000000000000000000000000000000000000000000000000000846040518463ffffffff1660e01b815260040161049e93929190610abf565b6020604051808303815f875af11580156104ba573d5f5f3e3d5ffd5b505050506040513d601f19601f820116820180604052508101906104de9190610b1e565b61051d576040517f08c379a000000000000000000000000000000000000000000000000000000000815260040161051490610b93565b60405180910390fd5b60015f868660405161053092919061090d565b90815260200160405180910390205f6101000a81548160ff0219169083151502179055507fe4781d46136b4f21ca6df7e7ba6ea68aa4cbdffb114d4ca5c50e29c0edc6b7208585604051610585929190610bdd565b60405180910390a15050506105986105c7565b5050565b6105a46105e1565b60026105b66105b1610622565b61064b565b5f0181905550565b5f600254905090565b60016105d96105d4610622565b61064b565b5f0181905550565b6105e9610654565b15610620576040517f3ee5aeb500000000000000000000000000000000000000000000000000000000815260040160405180910390fd5b565b5f7f9b779b17422d0df92223018b32b4d1fa46e071723d6817e2486d003becc55f005f1b905090565b5f819050919050565b5f6002610667610662610622565b61064b565b5f015414905090565b5f604051905090565b5f5ffd5b5f5ffd5b5f5ffd5b5f5ffd5b5f601f19601f8301169050919050565b7f4e487b71000000000000000000000000000000000000000000000000000000005f52604160045260245ffd5b6106cf82610689565b810181811067ffffffffffffffff821117156106ee576106ed610699565b5b80604052505050565b5f610700610670565b905061070c82826106c6565b919050565b5f67ffffffffffffffff82111561072b5761072a610699565b5b61073482610689565b9050602081019050919050565b828183375f83830152505050565b5f61076161075c84610711565b6106f7565b90508281526020810184848401111561077d5761077c610685565b5b610788848285610741565b509392505050565b5f82601f8301126107a4576107a3610681565b5b81356107b484826020860161074f565b91505092915050565b5f602082840312156107d2576107d1610679565b5b5f82013567ffffffffffffffff8111156107ef576107ee61067d565b5b6107fb84828501610790565b91505092915050565b5f8115159050919050565b61081881610804565b82525050565b5f6020820190506108315f83018461080f565b92915050565b5f5ffd5b5f5ffd5b5f5f83601f84011261085457610853610681565b5b8235905067ffffffffffffffff81111561087157610870610837565b5b60208301915083600182028301111561088d5761088c61083b565b5b9250929050565b5f5f602083850312156108aa576108a9610679565b5b5f83013567ffffffffffffffff8111156108c7576108c661067d565b5b6108d38582860161083f565b92509250509250929050565b5f81905092915050565b5f6108f483856108df565b9350610901838584610741565b82840190509392505050565b5f6109198284866108e9565b91508190509392505050565b5f82825260208201905092915050565b7f416c7265616479205061696400000000000000000000000000000000000000005f82015250565b5f610969600c83610925565b915061097482610935565b602082019050919050565b5f6020820190508181035f8301526109968161095d565b9050919050565b5f819050919050565b7f4e487b71000000000000000000000000000000000000000000000000000000005f52601160045260245ffd5b5f6109dd8261099d565b91506109e88361099d565b92508282026109f68161099d565b91508282048414831517610a0d57610a0c6109a6565b5b5092915050565b7f4e487b71000000000000000000000000000000000000000000000000000000005f52601260045260245ffd5b5f610a4b8261099d565b9150610a568361099d565b925082610a6657610a65610a14565b5b828204905092915050565b5f73ffffffffffffffffffffffffffffffffffffffff82169050919050565b5f610a9a82610a71565b9050919050565b610aaa81610a90565b82525050565b610ab98161099d565b82525050565b5f606082019050610ad25f830186610aa1565b610adf6020830185610aa1565b610aec6040830184610ab0565b949350505050565b610afd81610804565b8114610b07575f5ffd5b50565b5f81519050610b1881610af4565b92915050565b5f60208284031215610b3357610b32610679565b5b5f610b4084828501610b0a565b91505092915050565b7f4661696c656420746f2073656e64206d616e61000000000000000000000000005f82015250565b5f610b7d601383610925565b9150610b8882610b49565b602082019050919050565b5f6020820190508181035f830152610baa81610b71565b9050919050565b5f610bbc8385610925565b9350610bc9838584610741565b610bd283610689565b840190509392505050565b5f6020820190508181035f830152610bf6818486610bb1565b9050939250505056fea2646970667358221220e741c486be6080bcd42a09e477d4325d4d9321c181d1b7d23faa12df5ae81acc64736f6c63430008230033";

    private static String librariesLinkedBinary;

    public static final String FUNC_ARCHONPASS = "ArchonPass";

    public static final String FUNC_MASTERPASS = "MasterPass";

    public static final String FUNC_HASPAIDARCHONPASSLIST = "hasPaidArchonPassList";

    public static final String FUNC_HASPAIDMASTERPASSLIST = "hasPaidMasterPassList";

    public static final CustomError REENTRANCYGUARDREENTRANTCALL_ERROR = new CustomError("ReentrancyGuardReentrantCall", 
            Arrays.<TypeReference<?>>asList());
    ;

    public static final Event ARCHONPASSPURCHASED_EVENT = new Event("ArchonPassPurchased", 
            Arrays.<TypeReference<?>>asList(new TypeReference<Utf8String>() {}));
    ;

    public static final Event MASTERPASSPURCHASED_EVENT = new Event("MasterPassPurchased", 
            Arrays.<TypeReference<?>>asList(new TypeReference<Utf8String>() {}));
    ;

    protected PayToRankUpSmartContract(String contractAddress, Web3j web3j, Credentials credentials,
                                       ContractGasProvider contractGasProvider) {
        super(BINARY, contractAddress, web3j, credentials, contractGasProvider);
    }

    protected PayToRankUpSmartContract(String contractAddress, Web3j web3j,
                                       TransactionManager transactionManager, ContractGasProvider contractGasProvider) {
        super(BINARY, contractAddress, web3j, transactionManager, contractGasProvider);
    }

    public static List<ArchonPassPurchasedEventResponse> getArchonPassPurchasedEvents(
            TransactionReceipt transactionReceipt) {
        List<Contract.EventValuesWithLog> valueList = staticExtractEventParametersWithLog(ARCHONPASSPURCHASED_EVENT, transactionReceipt);
        ArrayList<ArchonPassPurchasedEventResponse> responses = new ArrayList<ArchonPassPurchasedEventResponse>(valueList.size());
        for (Contract.EventValuesWithLog eventValues : valueList) {
            ArchonPassPurchasedEventResponse typedResponse = new ArchonPassPurchasedEventResponse();
            typedResponse.log = eventValues.getLog();
            typedResponse.userId = (String) eventValues.getNonIndexedValues().get(0).getValue();
            responses.add(typedResponse);
        }
        return responses;
    }

    public static ArchonPassPurchasedEventResponse getArchonPassPurchasedEventFromLog(Log log) {
        Contract.EventValuesWithLog eventValues = staticExtractEventParametersWithLog(ARCHONPASSPURCHASED_EVENT, log);
        ArchonPassPurchasedEventResponse typedResponse = new ArchonPassPurchasedEventResponse();
        typedResponse.log = log;
        typedResponse.userId = (String) eventValues.getNonIndexedValues().get(0).getValue();
        return typedResponse;
    }

    public Flowable<ArchonPassPurchasedEventResponse> archonPassPurchasedEventFlowable(
            EthFilter filter) {
        return web3j.ethLogFlowable(filter).map(log -> getArchonPassPurchasedEventFromLog(log));
    }

    public Flowable<ArchonPassPurchasedEventResponse> archonPassPurchasedEventFlowable(
            DefaultBlockParameter startBlock, DefaultBlockParameter endBlock) {
        EthFilter filter = new EthFilter(startBlock, endBlock, getContractAddress());
        filter.addSingleTopic(EventEncoder.encode(ARCHONPASSPURCHASED_EVENT));
        return archonPassPurchasedEventFlowable(filter);
    }

    public static List<MasterPassPurchasedEventResponse> getMasterPassPurchasedEvents(
            TransactionReceipt transactionReceipt) {
        List<Contract.EventValuesWithLog> valueList = staticExtractEventParametersWithLog(MASTERPASSPURCHASED_EVENT, transactionReceipt);
        ArrayList<MasterPassPurchasedEventResponse> responses = new ArrayList<MasterPassPurchasedEventResponse>(valueList.size());
        for (Contract.EventValuesWithLog eventValues : valueList) {
            MasterPassPurchasedEventResponse typedResponse = new MasterPassPurchasedEventResponse();
            typedResponse.log = eventValues.getLog();
            typedResponse.userId = (String) eventValues.getNonIndexedValues().get(0).getValue();
            responses.add(typedResponse);
        }
        return responses;
    }

    public static MasterPassPurchasedEventResponse getMasterPassPurchasedEventFromLog(Log log) {
        Contract.EventValuesWithLog eventValues = staticExtractEventParametersWithLog(MASTERPASSPURCHASED_EVENT, log);
        MasterPassPurchasedEventResponse typedResponse = new MasterPassPurchasedEventResponse();
        typedResponse.log = log;
        typedResponse.userId = (String) eventValues.getNonIndexedValues().get(0).getValue();
        return typedResponse;
    }

    public Flowable<MasterPassPurchasedEventResponse> masterPassPurchasedEventFlowable(
            EthFilter filter) {
        return web3j.ethLogFlowable(filter).map(log -> getMasterPassPurchasedEventFromLog(log));
    }

    public Flowable<MasterPassPurchasedEventResponse> masterPassPurchasedEventFlowable(
            DefaultBlockParameter startBlock, DefaultBlockParameter endBlock) {
        EthFilter filter = new EthFilter(startBlock, endBlock, getContractAddress());
        filter.addSingleTopic(EventEncoder.encode(MASTERPASSPURCHASED_EVENT));
        return masterPassPurchasedEventFlowable(filter);
    }

    public RemoteFunctionCall<TransactionReceipt> ArchonPass(String _userID) {
        final Function function = new Function(
                FUNC_ARCHONPASS, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Utf8String(_userID)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> MasterPass(String _userID) {
        final Function function = new Function(
                FUNC_MASTERPASS, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Utf8String(_userID)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<Boolean> hasPaidArchonPassList(String userID) {
        final Function function = new Function(FUNC_HASPAIDARCHONPASSLIST, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Utf8String(userID)), 
                Arrays.<TypeReference<?>>asList(new TypeReference<Bool>() {}));
        return executeRemoteCallSingleValueReturn(function, Boolean.class);
    }

    public RemoteFunctionCall<Boolean> hasPaidMasterPassList(String userID) {
        final Function function = new Function(FUNC_HASPAIDMASTERPASSLIST, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Utf8String(userID)), 
                Arrays.<TypeReference<?>>asList(new TypeReference<Bool>() {}));
        return executeRemoteCallSingleValueReturn(function, Boolean.class);
    }

    public static PayToRankUpSmartContract load(String contractAddress, Web3j web3j,
                                                Credentials credentials, ContractGasProvider contractGasProvider) {
        return new PayToRankUpSmartContract(contractAddress, web3j, credentials, contractGasProvider);
    }

    public static PayToRankUpSmartContract load(String contractAddress, Web3j web3j,
                                                TransactionManager transactionManager, ContractGasProvider contractGasProvider) {
        return new PayToRankUpSmartContract(contractAddress, web3j, transactionManager, contractGasProvider);
    }

    public static RemoteCall<PayToRankUpSmartContract> deploy(Web3j web3j, Credentials credentials,
                                                              ContractGasProvider contractGasProvider, String tokenAddress) {
        String encodedConstructor = FunctionEncoder.encodeConstructor(Arrays.<Type>asList(new org.web3j.abi.datatypes.Address(160, tokenAddress)));
        return deployRemoteCall(PayToRankUpSmartContract.class, web3j, credentials, contractGasProvider, getDeploymentBinary(), encodedConstructor);
    }

    public static RemoteCall<PayToRankUpSmartContract> deploy(Web3j web3j,
                                                              TransactionManager transactionManager, ContractGasProvider contractGasProvider,
                                                              String tokenAddress) {
        String encodedConstructor = FunctionEncoder.encodeConstructor(Arrays.<Type>asList(new org.web3j.abi.datatypes.Address(160, tokenAddress)));
        return deployRemoteCall(PayToRankUpSmartContract.class, web3j, transactionManager, contractGasProvider, getDeploymentBinary(), encodedConstructor);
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

    public static class ArchonPassPurchasedEventResponse extends BaseEventResponse {
        public String userId;
    }

    public static class MasterPassPurchasedEventResponse extends BaseEventResponse {
        public String userId;
    }
}
