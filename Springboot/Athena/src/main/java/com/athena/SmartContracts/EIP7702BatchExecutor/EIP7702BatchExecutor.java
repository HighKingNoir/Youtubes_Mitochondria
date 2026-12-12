package com.athena.SmartContracts.EIP7702BatchExecutor;

import io.reactivex.Flowable;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.web3j.abi.EventEncoder;
import org.web3j.abi.TypeReference;
import org.web3j.abi.datatypes.Address;
import org.web3j.abi.datatypes.DynamicBytes;
import org.web3j.abi.datatypes.DynamicStruct;
import org.web3j.abi.datatypes.Event;
import org.web3j.abi.datatypes.Function;
import org.web3j.abi.datatypes.Type;
import org.web3j.abi.datatypes.generated.Uint256;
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
public class EIP7702BatchExecutor extends Contract {
    public static final String BINARY = "6080604052348015600e575f5ffd5b50610e968061001c5f395ff3fe608060405260043610610033575f3560e01c80630a6a49d8146100375780633f707e6b14610053578063affed0e01461006f575b5f5ffd5b610051600480360381019061004c91906105ce565b610099565b005b61006d6004803603810190610068919061065f565b610303565b005b34801561007a575f5ffd5b5061008361037f565b60405161009091906106b9565b60405180910390f35b824211156100dc576040517f08c379a00000000000000000000000000000000000000000000000000000000081526004016100d39061072c565b60405180910390fd5b5f5f5486866040516020016100f3939291906109ee565b6040516020818303038152906040528051906020012090505f8160405160200161011d9190610a9b565b6040516020818303038152906040528051906020012090506041848490501461017b576040517f08c379a000000000000000000000000000000000000000000000000000000000815260040161017290610b0a565b60405180910390fd5b5f5f5f863592506020870135915060408701355f1a90507f7fffffffffffffffffffffffffffffff5d576e7357a4501ddfe92f46681b20a0825f1c11156101f7576040517f08c379a00000000000000000000000000000000000000000000000000000000081526004016101ee90610b72565b60405180910390fd5b5f6001858386866040515f815260200160405260405161021a9493929190610bba565b6020604051602081039080840390855afa15801561023a573d5f5f3e3d5ffd5b5050506020604051035190505f73ffffffffffffffffffffffffffffffffffffffff168173ffffffffffffffffffffffffffffffffffffffff16141580156102ad57503073ffffffffffffffffffffffffffffffffffffffff168173ffffffffffffffffffffffffffffffffffffffff16145b6102ec576040517f08c379a00000000000000000000000000000000000000000000000000000000081526004016102e390610c47565b60405180910390fd5b6102f68b8b610384565b5050505050505050505050565b3073ffffffffffffffffffffffffffffffffffffffff163373ffffffffffffffffffffffffffffffffffffffff1614610371576040517f08c379a000000000000000000000000000000000000000000000000000000000815260040161036890610caf565b60405180910390fd5b61037b8282610384565b5050565b5f5481565b5f5f81548092919060010191905055505f8282905090505f5f90505b8181101561047c57368484838181106103bc576103bb610ccd565b5b90506020028101906103ce9190610d06565b90505f5f825f0160208101906103e49190610d2d565b73ffffffffffffffffffffffffffffffffffffffff16836020013584806040019061040f9190610d58565b60405161041d929190610de8565b5f6040518083038185875af1925050503d805f8114610457576040519150601f19603f3d011682016040523d82523d5f602084013e61045c565b606091505b50915091508161046e57805160208201fd5b8360010193505050506103a0565b503373ffffffffffffffffffffffffffffffffffffffff167f7ffb1df8fb1cb14bf915045200c5b519c9cdd3c996c3fa9e781810674194029c60015f546104c39190610e2d565b6040516104d091906106b9565b60405180910390a2505050565b5f5ffd5b5f5ffd5b5f5ffd5b5f5ffd5b5f5ffd5b5f5f83601f840112610506576105056104e5565b5b8235905067ffffffffffffffff811115610523576105226104e9565b5b60208301915083602082028301111561053f5761053e6104ed565b5b9250929050565b5f819050919050565b61055881610546565b8114610562575f5ffd5b50565b5f813590506105738161054f565b92915050565b5f5f83601f84011261058e5761058d6104e5565b5b8235905067ffffffffffffffff8111156105ab576105aa6104e9565b5b6020830191508360018202830111156105c7576105c66104ed565b5b9250929050565b5f5f5f5f5f606086880312156105e7576105e66104dd565b5b5f86013567ffffffffffffffff811115610604576106036104e1565b5b610610888289016104f1565b9550955050602061062388828901610565565b935050604086013567ffffffffffffffff811115610644576106436104e1565b5b61065088828901610579565b92509250509295509295909350565b5f5f60208385031215610675576106746104dd565b5b5f83013567ffffffffffffffff811115610692576106916104e1565b5b61069e858286016104f1565b92509250509250929050565b6106b381610546565b82525050565b5f6020820190506106cc5f8301846106aa565b92915050565b5f82825260208201905092915050565b7f5369676e617475726520657870697265640000000000000000000000000000005f82015250565b5f6107166011836106d2565b9150610721826106e2565b602082019050919050565b5f6020820190508181035f8301526107438161070a565b9050919050565b5f82825260208201905092915050565b5f819050919050565b5f73ffffffffffffffffffffffffffffffffffffffff82169050919050565b5f61078c82610763565b9050919050565b61079c81610782565b81146107a6575f5ffd5b50565b5f813590506107b781610793565b92915050565b5f6107cb60208401846107a9565b905092915050565b6107dc81610782565b82525050565b5f6107f06020840184610565565b905092915050565b61080181610546565b82525050565b5f5ffd5b5f5ffd5b5f5ffd5b5f5f8335600160200384360303811261082f5761082e61080f565b5b83810192508235915060208301925067ffffffffffffffff82111561085757610856610807565b5b60018202360383131561086d5761086c61080b565b5b509250929050565b5f82825260208201905092915050565b828183375f83830152505050565b5f601f19601f8301169050919050565b5f6108ae8385610875565b93506108bb838584610885565b6108c483610893565b840190509392505050565b5f606083016108e05f8401846107bd565b6108ec5f8601826107d3565b506108fa60208401846107e2565b61090760208601826107f8565b506109156040840184610813565b85830360408701526109288382846108a3565b925050508091505092915050565b5f61094183836108cf565b905092915050565b5f823560016060038336030381126109645761096361080f565b5b82810191505092915050565b5f602082019050919050565b5f610987838561074a565b9350836020840285016109998461075a565b805f5b878110156109dc5784840389526109b38284610949565b6109bd8582610936565b94506109c883610970565b925060208a0199505060018101905061099c565b50829750879450505050509392505050565b5f604082019050610a015f8301866106aa565b8181036020830152610a1481848661097c565b9050949350505050565b5f81905092915050565b7f19457468657265756d205369676e6564204d6573736167653a0a3332000000005f82015250565b5f610a5c601c83610a1e565b9150610a6782610a28565b601c82019050919050565b5f819050919050565b5f819050919050565b610a95610a9082610a72565b610a7b565b82525050565b5f610aa582610a50565b9150610ab18284610a84565b60208201915081905092915050565b7f496e76616c6964207369676e6174757265206c656e67746800000000000000005f82015250565b5f610af46018836106d2565b9150610aff82610ac0565b602082019050919050565b5f6020820190508181035f830152610b2181610ae8565b9050919050565b7f496e76616c6964207369676e6174757265202773272076616c756500000000005f82015250565b5f610b5c601b836106d2565b9150610b6782610b28565b602082019050919050565b5f6020820190508181035f830152610b8981610b50565b9050919050565b610b9981610a72565b82525050565b5f60ff82169050919050565b610bb481610b9f565b82525050565b5f608082019050610bcd5f830187610b90565b610bda6020830186610bab565b610be76040830185610b90565b610bf46060830184610b90565b95945050505050565b7f496e76616c6964207369676e61747572650000000000000000000000000000005f82015250565b5f610c316011836106d2565b9150610c3c82610bfd565b602082019050919050565b5f6020820190508181035f830152610c5e81610c25565b9050919050565b7f556e617574686f72697a65643a204f6e6c792077616c6c6574206f776e6572005f82015250565b5f610c99601f836106d2565b9150610ca482610c65565b602082019050919050565b5f6020820190508181035f830152610cc681610c8d565b9050919050565b7f4e487b71000000000000000000000000000000000000000000000000000000005f52603260045260245ffd5b5f5ffd5b5f5ffd5b5f5ffd5b5f82356001606003833603038112610d2157610d20610cfa565b5b80830191505092915050565b5f60208284031215610d4257610d416104dd565b5b5f610d4f848285016107a9565b91505092915050565b5f5f83356001602003843603038112610d7457610d73610cfa565b5b80840192508235915067ffffffffffffffff821115610d9657610d95610cfe565b5b602083019250600182023603831315610db257610db1610d02565b5b509250929050565b5f81905092915050565b5f610dcf8385610dba565b9350610ddc838584610885565b82840190509392505050565b5f610df4828486610dc4565b91508190509392505050565b7f4e487b71000000000000000000000000000000000000000000000000000000005f52601160045260245ffd5b5f610e3782610546565b9150610e4283610546565b9250828203905081811115610e5a57610e59610e00565b5b9291505056fea26469706673582212206cba00c269ae70093b7af34a2f4b483eda8f8a44f7ec29388fa4b18e9d69281064736f6c63430008230033";

    private static String librariesLinkedBinary;

    public static final String FUNC_EXECUTE = "execute";

    public static final String FUNC_EXECUTESPONSORED = "executeSponsored";

    public static final String FUNC_NONCE = "nonce";

    public static final Event BATCHEXECUTED_EVENT = new Event("BatchExecuted", 
            Arrays.<TypeReference<?>>asList(new TypeReference<Address>(true) {}, new TypeReference<Uint256>() {}));
    ;

    protected EIP7702BatchExecutor(String contractAddress, Web3j web3j, Credentials credentials,
            ContractGasProvider contractGasProvider) {
        super(BINARY, contractAddress, web3j, credentials, contractGasProvider);
    }

    protected EIP7702BatchExecutor(String contractAddress, Web3j web3j,
            TransactionManager transactionManager, ContractGasProvider contractGasProvider) {
        super(BINARY, contractAddress, web3j, transactionManager, contractGasProvider);
    }

    public static List<BatchExecutedEventResponse> getBatchExecutedEvents(
            TransactionReceipt transactionReceipt) {
        List<Contract.EventValuesWithLog> valueList = staticExtractEventParametersWithLog(BATCHEXECUTED_EVENT, transactionReceipt);
        ArrayList<BatchExecutedEventResponse> responses = new ArrayList<BatchExecutedEventResponse>(valueList.size());
        for (Contract.EventValuesWithLog eventValues : valueList) {
            BatchExecutedEventResponse typedResponse = new BatchExecutedEventResponse();
            typedResponse.log = eventValues.getLog();
            typedResponse.userAddress = (String) eventValues.getIndexedValues().get(0).getValue();
            typedResponse.nonce = (BigInteger) eventValues.getNonIndexedValues().get(0).getValue();
            responses.add(typedResponse);
        }
        return responses;
    }

    public static BatchExecutedEventResponse getBatchExecutedEventFromLog(Log log) {
        Contract.EventValuesWithLog eventValues = staticExtractEventParametersWithLog(BATCHEXECUTED_EVENT, log);
        BatchExecutedEventResponse typedResponse = new BatchExecutedEventResponse();
        typedResponse.log = log;
        typedResponse.userAddress = (String) eventValues.getIndexedValues().get(0).getValue();
        typedResponse.nonce = (BigInteger) eventValues.getNonIndexedValues().get(0).getValue();
        return typedResponse;
    }

    public Flowable<BatchExecutedEventResponse> batchExecutedEventFlowable(EthFilter filter) {
        return web3j.ethLogFlowable(filter).map(log -> getBatchExecutedEventFromLog(log));
    }

    public Flowable<BatchExecutedEventResponse> batchExecutedEventFlowable(
            DefaultBlockParameter startBlock, DefaultBlockParameter endBlock) {
        EthFilter filter = new EthFilter(startBlock, endBlock, getContractAddress());
        filter.addSingleTopic(EventEncoder.encode(BATCHEXECUTED_EVENT));
        return batchExecutedEventFlowable(filter);
    }

    public RemoteFunctionCall<TransactionReceipt> execute(List<Call> calls, BigInteger weiValue) {
        final Function function = new Function(
                FUNC_EXECUTE, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicArray<Call>(Call.class, calls)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function, weiValue);
    }

    public RemoteFunctionCall<TransactionReceipt> executeSponsored(List<Call> calls,
            BigInteger deadline, byte[] signature, BigInteger weiValue) {
        final Function function = new Function(
                FUNC_EXECUTESPONSORED, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicArray<Call>(Call.class, calls), 
                new org.web3j.abi.datatypes.generated.Uint256(deadline), 
                new org.web3j.abi.datatypes.DynamicBytes(signature)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function, weiValue);
    }

    public RemoteFunctionCall<BigInteger> nonce() {
        final Function function = new Function(FUNC_NONCE, 
                Arrays.<Type>asList(), 
                Arrays.<TypeReference<?>>asList(new TypeReference<Uint256>() {}));
        return executeRemoteCallSingleValueReturn(function, BigInteger.class);
    }

    public static EIP7702BatchExecutor load(String contractAddress, Web3j web3j,
            Credentials credentials, ContractGasProvider contractGasProvider) {
        return new EIP7702BatchExecutor(contractAddress, web3j, credentials, contractGasProvider);
    }

    public static EIP7702BatchExecutor load(String contractAddress, Web3j web3j,
            TransactionManager transactionManager, ContractGasProvider contractGasProvider) {
        return new EIP7702BatchExecutor(contractAddress, web3j, transactionManager, contractGasProvider);
    }

    public static RemoteCall<EIP7702BatchExecutor> deploy(Web3j web3j, Credentials credentials,
            ContractGasProvider contractGasProvider) {
        return deployRemoteCall(EIP7702BatchExecutor.class, web3j, credentials, contractGasProvider, getDeploymentBinary(), "");
    }

    public static RemoteCall<EIP7702BatchExecutor> deploy(Web3j web3j,
            TransactionManager transactionManager, ContractGasProvider contractGasProvider) {
        return deployRemoteCall(EIP7702BatchExecutor.class, web3j, transactionManager, contractGasProvider, getDeploymentBinary(), "");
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

    public static class Call extends DynamicStruct {
        public String to;

        public BigInteger value;

        public byte[] data;

        public Call(String to, BigInteger value, byte[] data) {
            super(new org.web3j.abi.datatypes.Address(160, to), 
                    new org.web3j.abi.datatypes.generated.Uint256(value), 
                    new org.web3j.abi.datatypes.DynamicBytes(data));
            this.to = to;
            this.value = value;
            this.data = data;
        }

        public Call(Address to, Uint256 value, DynamicBytes data) {
            super(to, value, data);
            this.to = to.getValue();
            this.value = value.getValue();
            this.data = data.getValue();
        }
    }

    public static class BatchExecutedEventResponse extends BaseEventResponse {
        public String userAddress;

        public BigInteger nonce;
    }
}
