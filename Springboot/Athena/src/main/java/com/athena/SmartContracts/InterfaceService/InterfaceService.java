package com.athena.SmartContracts.InterfaceService;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import org.web3j.abi.FunctionEncoder;
import org.web3j.abi.TypeReference;
import org.web3j.abi.datatypes.Address;
import org.web3j.abi.datatypes.Bool;
import org.web3j.abi.datatypes.CustomError;
import org.web3j.abi.datatypes.DynamicArray;
import org.web3j.abi.datatypes.DynamicStruct;
import org.web3j.abi.datatypes.Function;
import org.web3j.abi.datatypes.Type;
import org.web3j.abi.datatypes.Utf8String;
import org.web3j.abi.datatypes.generated.Uint256;
import org.web3j.abi.datatypes.generated.Uint8;
import org.web3j.abi.datatypes.reflection.Parameterized;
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
public class InterfaceService extends Contract {
    public static final String BINARY = "610100346100b757601f61254c38819003918201601f19168301916001600160401b038311848410176100bb578084926060946040528339810103126100b757610048816100cf565b90610061604061005a602084016100cf565b92016100cf565b913360805260a05260c05260e05260405161246890816100e48239608051818181610617015261076c015260a051818181610a030152612241015260c0518181816104e501526120df015260e051816108ce0152f35b5f80fd5b634e487b7160e01b5f52604160045260245ffd5b51906001600160a01b03821682036100b75756fe60806040526004361015610011575f80fd5b5f3560e01c80632f8e1fee1461019457806333a914d51461018f57806333b1f2851461018a5780634049975a1461018557806342f1181e1461018057806356e0e0fa1461017b57806364ac08bd146101765780636593ceb914610171578063707129391461016c5780638bd2972c146101675780638c5b1089146101625780639179d5441461015d578063ca705bec14610158578063cb569b6014610153578063cc7f8a7e1461014e578063cfad710314610149578063d631888314610144578063e15e96381461013f578063efc0ab4a1461013a578063f34974d614610135578063f5a13a0314610130578063f8b8b51a1461012b578063f972d88a146101265763fd44b1a914610121575f80fd5b610eb2565b610e9b565b610e84565b610d44565b610bc1565b610b8a565b610b73565b610b5c565b610b45565b610b11565b610acc565b610ab5565b610a9e565b6109b0565b61084b565b610751565b61073a565b610723565b61070c565b6105dc565b610585565b610441565b6103fb565b610365565b634e487b7160e01b5f52604160045260245ffd5b90601f801991011681019081106001600160401b038211176101ce57604052565b610199565b6001600160401b0381116101ce57601f01601f191660200190565b9291926101fa826101d3565b9161020860405193846101ad565b829481845281830111610224578281602093845f960137010152565b5f80fd5b602060031982011261022457600435906001600160401b038211610224578060238301121561022457816024610263936004013591016101ee565b90565b90600182811c92168015610294575b602083101461028057565b634e487b7160e01b5f52602260045260245ffd5b91607f1691610275565b60405190815f8254926102b084610266565b808452936001811690811561031957506001146102d5575b50610263925003826101ad565b90505f9291925260205f20905f915b8183106102fd575050906020610263928201015f6102c8565b60209193508060019154838588010152019101909183926102e4565b90506020925061026394915060ff191682840152151560051b8201015f6102c8565b602060409281835280519182918282860152018484015e5f828201840152601f01601f1916010190565b34610224576103a561039960208061037c36610228565b604051928184925191829101835e8101600181520301902061029e565b6040519182918261033b565b0390f35b906020600319830112610224576004356001600160401b0381116102245760040182601f82011215610224578035926001600160401b038411610224576020808301928560051b010111610224579190565b346102245761041261040c366103a9565b9061115c565b005b9181601f84011215610224578235916001600160401b038311610224576020838186019501011161022457565b34610224576060366003190112610224576004356001600160401b03811161022457610471903690600401610414565b906024356001600160401b03811161022457610491903690600401610414565b92604435916104a08285611df5565b1561052257610412946104e3610509926104d561051d966040519485936333b1f28560e01b6020860152888b6024870161121b565b03601f1981018352826101ad565b7f00000000000000000000000000000000000000000000000000000000000000006123f9565b335f90815260208190526040902092610ff3565b6112b2565b6040516301d6555960e61b815260206004820152603460248201527f496e76616c6964206368616e6e656c49643a204d75737420626520612032342d6044820152736368617261637465722068657820737472696e6760601b6064820152608490fd5b3461022457610412610596366103a9565b90611481565b600435906001600160a01b038216820361022457565b602435906001600160a01b038216820361022457565b35906001600160a01b038216820361022457565b34610224576020366003190112610224576105f561059c565b60018060a01b0381165f525f60205261061160405f2054610266565b6106c7577f00000000000000000000000000000000000000000000000000000000000000006001600160a01b0316330361066f576104129061066a610654611540565b9160018060a01b03165f525f60205260405f2090565b611565565b60405162461bcd60e51b815260206004820152602a60248201527f43616c6c6572206d7573742062652066726f6d20596f75547562652057616c6c6044820152696574206164647265737360b01b6064820152608490fd5b60405162461bcd60e51b815260206004820152601a60248201527f4164647265737320616c726561647920617574686f72697a65640000000000006044820152606490fd5b346102245761041261071d366103a9565b90611727565b3461022457610412610734366103a9565b90611930565b346102245761041261074b366103a9565b906119b7565b346102245760203660031901126102245761076a61059c565b7f00000000000000000000000000000000000000000000000000000000000000006001600160a01b0316330361066f5760018060a01b0381165f525f6020526107b560405f20610ee6565b602081519101206107c4611540565b60208151910120036107ef576001600160a01b03165f90815260208190526040902061041290611a6c565b60405162461bcd60e51b81526020600482015260166024820152751059191c995cdcc81b9bdd08185d5d1a1bdc9a5e995960521b6044820152606490fd5b6044359060ff8216820361022457565b359060ff8216820361022457565b34610224576060366003190112610224576004356001600160401b0381116102245761087b903690600401610414565b906108846105b2565b9161088d61082d565b906108988184611df5565b15610906576108f261051d926108cc610412966104d56040519384926322f4a5cb60e21b6020850152878a60248601611acc565b7f00000000000000000000000000000000000000000000000000000000000000006123f9565b335f9081526020819052604090209261100c565b6040516301d6555960e61b815260206004820152603160248201527f496e76616c6964207573657249643a204d75737420626520612032342d6368616044820152707261637465722068657820737472696e6760781b6064820152608490fd5b608060031982011261022457600435906001600160401b0382116102245761099091600401610414565b909160243590604435906064356001600160a01b03811681036102245790565b34610224576109be36610966565b916109cc8486959396611df5565b15610a3b5761041294610a01610a27926104d561051d96604051948593638c5b108960e01b6020860152888b60248701611afc565b7f00000000000000000000000000000000000000000000000000000000000000006123f9565b335f90815260208190526040902092611025565b6040516301d6555960e61b815260206004820152603460248201527f496e76616c696420636f6e74656e7449643a204d75737420626520612032342d6044820152736368617261637465722068657820737472696e6760601b6064820152608490fd5b3461022457610412610aaf366103a9565b90611bc7565b3461022457610412610ac6366103a9565b90611cfe565b34610224576020366003190112610224576004356001600160401b03811161022457610b07610b016020923690600401610414565b90611df5565b6040519015158152f35b34610224576103a5610399602080610b2836610228565b604051928184925191829101835e8101600281520301902061029e565b3461022457610412610b56366103a9565b90611eff565b3461022457610412610b6d366103a9565b90611f7d565b3461022457610412610b84366103a9565b90611ffb565b34610224576020366003190112610224576001600160a01b03610bab61059c565b165f525f6020526103a561039960405f2061029e565b34610224576040366003190112610224576004356001600160401b03811161022457610bf1903690600401610414565b6024356001600160401b03811161022457610c10903690600401610414565b91335f525f60205260405f206040515f9181815493610c2e85610266565b9283835260208301956001811690815f14610d255750600114610ce1575b50610c59925003826101ad565b519020610c6e610c698387610ff3565b610ee6565b6020815191012003610c835761041293612079565b60405162461bcd60e51b815260206004820152603060248201527f556e617574686f72697a6564204163636573733a204368616e6e656c2061636360448201526f0cae6e640d6caf240dad2e6dac2e8c6d60831b6064820152608490fd5b90505f9291925260205f20905f915b818310610d09575050906020610c59928201015f610c4c565b6020919350806001915483858801015201910190918392610cf0565b60ff1916875250610c5993151560051b830160200191505f9050610c4c565b3461022457610d5236610966565b92919091335f525f60205260405f206040515f9181815493610d7385610266565b9283835260208301956001811690815f14610e655750600114610e21575b50610d9e925003826101ad565b519020610dae610c698388611025565b6020815191012003610dc357610412946121f7565b60405162461bcd60e51b815260206004820152603060248201527f556e617574686f72697a6564204163636573733a2041756374696f6e2061636360448201526f0cae6e640d6caf240dad2e6dac2e8c6d60831b6064820152608490fd5b90505f9291925260205f20905f915b818310610e49575050906020610d9e928201015f610d91565b6020919350806001915483858801015201910190918392610e30565b60ff1916875250610d9e93151560051b830160200191505f9050610d91565b3461022457610412610e95366103a9565b906122f4565b3461022457610412610eac366103a9565b9061237b565b34610224576103a5610399602080610ec936610228565b604051928184925191829101835e8101600381520301902061029e565b9060405191825f825492610ef984610266565b8084529360018116908115610f645750600114610f20575b50610f1e925003836101ad565b565b90505f9291925260205f20905f915b818310610f48575050906020610f1e928201015f610f11565b6020919350806001915483858901015201910190918492610f2f565b905060209250610f1e94915060ff191682840152151560051b8201015f610f11565b634e487b7160e01b5f52603260045260245ffd5b9190811015610fbc5760051b81013590607e1981360301821215610224570190565b610f86565b903590601e198136030182121561022457018035906001600160401b0382116102245760200191813603831361022457565b6020908260405193849283378101600281520301902090565b6020908260405193849283378101600381520301902090565b6020908260405193849283378101600181520301902090565b9035601e19823603018112156102245701602081359101916001600160401b03821161022457813603831361022457565b908060209392818452848401375f828201840152601f01601f1916010190565b909180602083016020845252604082019260408260051b8401019381935f91607e1984360301915b8584106110c8575050505050505090565b90919293949596603f1982820301835287359084821215610224576020809188600194019060608061114561112a611111611103878061103e565b60808852608088019161106f565b61111d8888018861103e565b908783038a89015261106f565b611137604087018761103e565b90868303604088015261106f565b9301359101529901930194019291959493906110b7565b811561121757335f90815260208190526040902061117990610ee6565b602081519101205f905f5b8481106111b557505050906104e3610f1e926104d56040519384926333a914d560e01b60208501526024840161108f565b6111c96111c3828787610f9a565b80610fc1565b6111d43682846101ee565b60208151910120918583036111ef575b505050600101611184565b6112009293955090610c6991610ff3565b602081519101208203610c83579160015f806111e4565b5050565b959493611237604094926112459460608a5260608a019161106f565b91878303602089015261106f565b930152565b5f5b82811061125857505050565b5f8282015560010161124c565b91601f821161127357505050565b80821161127f57505050565b610f1e925f5260205f20916020601f830160051c92106112aa575b601f82910160051c03910161124a565b5f915061129a565b919091828114611399576112c68354610266565b6001600160401b0381116101ce576112e8816112e28454610266565b84611265565b5f93601f82116001146113275761131892939482915f9261131c575b50508160011b915f199060031b1c19161790565b9055565b015490505f80611304565b611339601f198316915f5260205f2090565b94611347845f5260205f2090565b915f5b81811061138157509583600195969710611369575b505050811b019055565b01545f1960f88460031b161c191690555f808061135f565b9192600180602092868b01548155019401920161134a565b509050565b9190811015610fbc5760051b81013590605e1981360301821215610224570190565b82602082016020835252604081019260408160051b83010193835f91605e1982360301945b8484106113f6575050505050505090565b90919293949596603f19828203018352873587811215610224576020611470600193878394019061146261145761143e611430858061103e565b60608652606086019161106f565b61144a8786018661103e565b908583038987015261106f565b92604081019061103e565b91604081850391015261106f565b9901930194019291959493906113e5565b811561121757335f90815260208190526040902061149e90610ee6565b602081519101205f905f5b8481106114da57505050906108cc610f1e926104d5604051938492632024cbad60e11b6020850152602484016113c0565b6114f26114e882878761139e565b6040810190610fc1565b6114fd3682846101ee565b6020815191012091858303611518575b5050506001016114a9565b6115299293955090610c6991610ff3565b602081519101208203610c83579160015f8061150d565b6040519061154f6040836101ad565b6007825266596f755475626560c81b6020830152565b91909182516001600160401b0381116101ce57611586816112e28454610266565b6020601f82116001146115c05781906113189394955f926115b55750508160011b915f199060031b1c19161790565b015190505f80611304565b601f198216906115d3845f5260205f2090565b915f5b81811061160c575095836001959697106115f457505050811b019055565b01515f1960f88460031b161c191690555f808061135f565b9192602060018192868b0151815501940192016115d6565b9190811015610fbc5760051b81013590609e1981360301821215610224570190565b909180602083016020845252604082019260408260051b8401019381935f91609e1984360301915b85841061167f575050505050505090565b90919293949596603f19828203018352873590848212156102245760208091886001940190608060ff611712826117016116e66116cd6116bf898061103e565b60a08a5260a08a019161106f565b6116d98a8a018a61103e565b908983038c8b015261106f565b6116f3604089018961103e565b9088830360408a015261106f565b95606081013560608701520161083d565b1691015299019301940192919594939061166e565b811561121757335f90815260208190526040902061174490610ee6565b602081519101205f905f5b84811061178057505050906104e3610f1e926104d5604051938492632b70707d60e11b602085015260248401611646565b61178e6111c3828787611624565b6117993682846101ee565b60208151910120918583036117b4575b50505060010161174f565b6117c59293955090610c6991610ff3565b602081519101208203610c83579160015f806117a9565b9190811015610fbc5760051b81013590603e1981360301821215610224570190565b90602083828152019260208260051b82010193835f925b8484106118255750505050505090565b90919293949560208061184d600193601f198682030188526118478b8861103e565b9061106f565b9801940194019294939190611815565b9035603e1982360301811215610224570190565b91806020840160208552526040830160408260051b85010193835f915b84831061189e5750505050505090565b909192939495603f198282030185526118b7878461185d565b906118d36118c5838061103e565b60408452604084019161106f565b916020810135601e1982360301811215610224570190602082359201906001600160401b038311610224578260051b3603821361022457836020938493838561192295600199039101526117fe565b98019695019301919061188e565b9190801561139957335f90815260208190526040902061194f90610ee6565b602081519101205f5b828110611988575050610a01610f1e92936104d56040519384926364ac08bd60e01b602085015260248401611871565b6119a2610c6961199c6111c384878a6117dc565b90611025565b602081519101208203610dc357600101611958565b811561121757335f9081526020819052604090206119d490610ee6565b602081519101205f905f5b848110611a1057505050906108cc610f1e926104d5604051938492636593ceb960e01b6020850152602484016113c0565b611a1e6114e882878761139e565b611a293682846101ee565b6020815191012091858303611a44575b5050506001016119df565b611a559293955090610c6991610ff3565b602081519101208203610c83579160015f80611a39565b611a768154610266565b9081611a80575050565b81601f5f9311600114611a91575055565b81835260208320611aae91601f0160051c8419019060010161124a565b808252602082209081548360011b9084198560031b1c191617905555565b929493611ae660ff9260409460608752606087019161106f565b6001600160a01b03909616602085015216910152565b9390611b169060609497969360808752608087019161106f565b602085019690965260408401526001600160a01b0316910152565b9180602084016020855252604083019260408260051b82010193835f925b848410611b5f5750505050505090565b909192939495602080611bb7600193603f19868203018852611b818b8861185d565b90611baa611ba0611b92848061103e565b60408552604085019161106f565b928581019061103e565b918581850391015261106f565b9801940194019294939190611b4f565b811561121757335f908152602081905260409020611be490610ee6565b602081519101205f905f5b848110611c2057505050906104e3610f1e926104d560405193849263245e755160e21b602085015260248401611b31565b611c2e6111c38287876117dc565b611c393682846101ee565b6020815191012091858303611c54575b505050600101611bef565b611c659293955090610c6991610ff3565b602081519101208203610c83579160015f80611c49565b9180602084016020855252604083019260408260051b82010193835f925b848410611caa5750505050505090565b909192939495602080600192603f19858203018752611cc98a8761185d565b9082611cd8611b92848061103e565b92611cea82888060a01b0392016105c8565b169101529801940194019294939190611c9a565b9190801561139957335f908152602081905260409020611d1d90610ee6565b602081519101205f5b828110611d565750506108cc610f1e92936104d560405193849263329c16fb60e21b602085015260248401611c7c565b611d70610c69611d6a6111c384878a6117dc565b9061100c565b602081519101208203611d8557600101611d26565b60405162461bcd60e51b815260206004820152603160248201527f556e617574686f72697a6564204163636573733a2057617243686573742061636044820152700c6cae6e640d6caf240dad2e6dac2e8c6d607b1b6064820152608490fd5b908151811015610fbc570160200190565b611e009136916101ee565b6018815103611ece575f5b60188110611e1a575050600190565b611e45611e38611e2a8385611de4565b516001600160f81b03191690565b6001600160f81b03191690565b600360fc1b81101580611ec0575b159081611e9b575b81611e74575b50611e6e57600101611e0b565b50505f90565b604160f81b811015915081611e8c575b50155f611e61565b602360f91b101590505f611e84565b9050606160f81b81101580611eb2575b1590611e5b565b50603360f91b811115611eab565b50603960f81b811115611e53565b505f90565b90821015610fbc57611eea9160051b810190610fc1565b9091565b9160206102639381815201916117fe565b9190801561139957335f908152602081905260409020611f1e90610ee6565b602081519101205f5b828110611f57575050610a01610f1e92936104d560405193849263cfad710360e01b602085015260248401611eee565b611f68610c6961199c838689611ed3565b602081519101208203610dc357600101611f27565b9190801561139957335f908152602081905260409020611f9c90610ee6565b602081519101205f5b828110611fd55750506108cc610f1e92936104d560405193849263d631888360e01b602085015260248401611eee565b611fe6610c69611d6a838689611ed3565b602081519101208203611d8557600101611fa5565b9190801561139957335f90815260208190526040902061201a90610ee6565b602081519101205f5b8281106120535750506108cc610f1e92936104d5604051938492631c2bd2c760e31b602085015260248401611eee565b612064610c69611d6a838689611ed3565b602081519101208203611d8557600101612023565b6104d56120ab936120bd939560405195869460208601986379a4ba6b60e11b8a5260406024880152606487019161106f565b8481036023190160448601529161106f565b335f525f6020526120d160405f2054610266565b1561219c575f9182915190827f00000000000000000000000000000000000000000000000000000000000000005af13d15612194573d90612111826101d3565b9161211f60405193846101ad565b82523d5f602084013e5b156121315750565b80511561214057805190602001fd5b60405162461bcd60e51b815260206004820152602660248201527f5472616e73616374696f6e204661696c65643a204e6f20726561736f6e2070726044820152651bdd9a59195960d21b6064820152608490fd5b606090612129565b60405162461bcd60e51b815260206004820152602d60248201527f556e617574686f72697a6564204163636573733a20496e76616c69642065786560448201526c6375746f72206164647265737360981b6064820152608490fd5b60405163f5a13a0360e01b6020820190815295909461221f9486946104d59460248701611afc565b335f525f60205261223360405f2054610266565b1561219c575f9182915190827f00000000000000000000000000000000000000000000000000000000000000005af13d15612194573d90612111826101d3565b9180602084016020855252604083019260408260051b82010193835f925b8484106122a15750505050505090565b909192939495602080600192603f198582030187526122c08a8761185d565b9082806122de6122d0858061103e565b60408652604086019161106f565b9301359101529801940194019294939190612291565b9190801561139957335f90815260208190526040902061231390610ee6565b602081519101205f5b82811061234c5750506104e3610f1e92936104d5604051938492637c5c5a8d60e11b602085015260248401612273565b612366610c696123606111c384878a6117dc565b90610ff3565b602081519101208203610c835760010161231c565b9190801561139957335f90815260208190526040902061239a90610ee6565b602081519101205f5b8281106123d3575050610a01610f1e92936104d5604051938492637cb96c4560e11b602085015260248401611eee565b6123e4610c6961199c838689611ed3565b602081519101208203610dc3576001016123a3565b335f525f60205261240d60405f2054610266565b1561219c57815f92918360208194519301915af13d15612194573d90612111826101d356fea2646970667358221220d6783502bfb1889d50552d7ffdb9f72d35ef9739cb64a39fd026bc682df6a8bd64736f6c63430008230033";

    private static String librariesLinkedBinary;

    public static final String FUNC_ADDAUTHORIZEDADDRESS = "addAuthorizedAddress";

    public static final String FUNC_ADDCHANNEL = "addChannel";

    public static final String FUNC_ADDCONTENTCREATOR = "addContentCreator";

    public static final String FUNC_ADDRESSAUTHORIZATIONKEY = "addressAuthorizationKey";

    public static final String FUNC_AUCTIONACCESSKEY = "auctionAccessKey";

    public static final String FUNC_CHANGECHANNELNAME = "changeChannelName";

    public static final String FUNC_CHANNELACCESSKEY = "channelAccessKey";

    public static final String FUNC_CREATENEWAUCTION = "createNewAuction";

    public static final String FUNC_INCREASECREATORRANKS = "increaseCreatorRanks";

    public static final String FUNC_ISVALIDOBJECTID = "isValidObjectId";

    public static final String FUNC_PAYFORCONTENT = "payForContent";

    public static final String FUNC_REACTIVATEAUCTION = "reactivateAuction";

    public static final String FUNC_REMOVEAUTHORIZEDADDRESS = "removeAuthorizedAddress";

    public static final String FUNC_RETURNBIDS = "returnBids";

    public static final String FUNC_SENDMANA = "sendMana";

    public static final String FUNC_SENDREFUNDPAYMENTS = "sendRefundPayments";

    public static final String FUNC_SENDWATCHNOWPAYLATERREFUNDPAYMENTS = "sendWatchNowPayLaterRefundPayments";

    public static final String FUNC_SENDWEEKLYMANA = "sendWeeklyMana";

    public static final String FUNC_SETAUCTIONTONOTPURCHASABLE = "setAuctionToNotPurchasable";

    public static final String FUNC_UPDATEAVERAGEWEEKLYVIEWERS = "updateAverageWeeklyViewers";

    public static final String FUNC_UPDATEPERSONALWALLETS = "updatePersonalWallets";

    public static final String FUNC_WARCHESTACCESSKEY = "warChestAccessKey";

    public static final String FUNC_WATCHNOWPAYLATER = "watchNowPayLater";

    public static final String FUNC_WATCHNOWPAYLATERPAYMENTS = "watchNowPayLaterPayments";

    public static final CustomError INVALIDBSONOBJECTID_ERROR = new CustomError("InvalidBSONObjectId", 
            Arrays.<TypeReference<?>>asList(new TypeReference<Utf8String>() {}));
    ;

    protected InterfaceService(String contractAddress, Web3j web3j, Credentials credentials,
            ContractGasProvider contractGasProvider) {
        super(BINARY, contractAddress, web3j, credentials, contractGasProvider);
    }

    protected InterfaceService(String contractAddress, Web3j web3j,
            TransactionManager transactionManager, ContractGasProvider contractGasProvider) {
        super(BINARY, contractAddress, web3j, transactionManager, contractGasProvider);
    }

    public RemoteFunctionCall<TransactionReceipt> addAuthorizedAddress(String _newAddress) {
        final Function function = new Function(
                FUNC_ADDAUTHORIZEDADDRESS, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Address(160, _newAddress)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> addChannel(String _channelId, String _channelName,
            BigInteger _averageWeeklyViewers) {
        final Function function = new Function(
                FUNC_ADDCHANNEL, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Utf8String(_channelId), 
                new org.web3j.abi.datatypes.Utf8String(_channelName), 
                new org.web3j.abi.datatypes.generated.Uint256(_averageWeeklyViewers)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> addContentCreator(String _userId,
            String _personalWallet, BigInteger _rank) {
        final Function function = new Function(
                FUNC_ADDCONTENTCREATOR, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Utf8String(_userId), 
                new org.web3j.abi.datatypes.Address(160, _personalWallet), 
                new org.web3j.abi.datatypes.generated.Uint8(_rank)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<String> addressAuthorizationKey(String param0) {
        final Function function = new Function(FUNC_ADDRESSAUTHORIZATIONKEY, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Address(160, param0)), 
                Arrays.<TypeReference<?>>asList(new TypeReference<Utf8String>() {}));
        return executeRemoteCallSingleValueReturn(function, String.class);
    }

    public RemoteFunctionCall<String> auctionAccessKey(String contentId) {
        final Function function = new Function(FUNC_AUCTIONACCESSKEY, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Utf8String(contentId)), 
                Arrays.<TypeReference<?>>asList(new TypeReference<Utf8String>() {}));
        return executeRemoteCallSingleValueReturn(function, String.class);
    }

    public RemoteFunctionCall<TransactionReceipt> changeChannelName(String _channelId,
            String _newChannelName) {
        final Function function = new Function(
                FUNC_CHANGECHANNELNAME, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Utf8String(_channelId), 
                new org.web3j.abi.datatypes.Utf8String(_newChannelName)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<String> channelAccessKey(String channelId) {
        final Function function = new Function(FUNC_CHANNELACCESSKEY, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Utf8String(channelId)), 
                Arrays.<TypeReference<?>>asList(new TypeReference<Utf8String>() {}));
        return executeRemoteCallSingleValueReturn(function, String.class);
    }

    public RemoteFunctionCall<TransactionReceipt> createNewAuction(String _contentId,
            BigInteger _maxWinners, BigInteger _minEntryCost, String _creatorAddress) {
        final Function function = new Function(
                FUNC_CREATENEWAUCTION, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Utf8String(_contentId), 
                new org.web3j.abi.datatypes.generated.Uint256(_maxWinners), 
                new org.web3j.abi.datatypes.generated.Uint256(_minEntryCost), 
                new org.web3j.abi.datatypes.Address(160, _creatorAddress)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> increaseCreatorRanks(List<String> _userIds) {
        final Function function = new Function(
                FUNC_INCREASECREATORRANKS, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicArray<org.web3j.abi.datatypes.Utf8String>(
                        org.web3j.abi.datatypes.Utf8String.class,
                        org.web3j.abi.Utils.typeMap(_userIds, org.web3j.abi.datatypes.Utf8String.class))), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<Boolean> isValidObjectId(String str) {
        final Function function = new Function(FUNC_ISVALIDOBJECTID, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Utf8String(str)), 
                Arrays.<TypeReference<?>>asList(new TypeReference<Bool>() {}));
        return executeRemoteCallSingleValueReturn(function, Boolean.class);
    }

    public RemoteFunctionCall<TransactionReceipt> payForContent(List<PaymentRequest> _requests) {
        final Function function = new Function(
                FUNC_PAYFORCONTENT, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicArray<PaymentRequest>(PaymentRequest.class, _requests)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> reactivateAuction(String _contentId,
            BigInteger _maxWinners, BigInteger _minEntryCost, String _creatorAddress) {
        final Function function = new Function(
                FUNC_REACTIVATEAUCTION, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Utf8String(_contentId), 
                new org.web3j.abi.datatypes.generated.Uint256(_maxWinners), 
                new org.web3j.abi.datatypes.generated.Uint256(_minEntryCost), 
                new org.web3j.abi.datatypes.Address(160, _creatorAddress)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> removeAuthorizedAddress(
            String _addressAuthorizationKey) {
        final Function function = new Function(
                FUNC_REMOVEAUTHORIZEDADDRESS, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Address(160, _addressAuthorizationKey)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> returnBids(List<ReturnBidsRequest> _requests) {
        final Function function = new Function(
                FUNC_RETURNBIDS, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicArray<ReturnBidsRequest>(ReturnBidsRequest.class, _requests)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> sendMana(List<String> _contentIds) {
        final Function function = new Function(
                FUNC_SENDMANA, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicArray<org.web3j.abi.datatypes.Utf8String>(
                        org.web3j.abi.datatypes.Utf8String.class,
                        org.web3j.abi.Utils.typeMap(_contentIds, org.web3j.abi.datatypes.Utf8String.class))), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> sendRefundPayments(
            List<RefundRequest> _requests) {
        final Function function = new Function(
                FUNC_SENDREFUNDPAYMENTS, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicArray<RefundRequest>(RefundRequest.class, _requests)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> sendWatchNowPayLaterRefundPayments(
            List<RefundRequest> _requests) {
        final Function function = new Function(
                FUNC_SENDWATCHNOWPAYLATERREFUNDPAYMENTS, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicArray<RefundRequest>(RefundRequest.class, _requests)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> sendWeeklyMana(List<String> _userIds) {
        final Function function = new Function(
                FUNC_SENDWEEKLYMANA, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicArray<org.web3j.abi.datatypes.Utf8String>(
                        org.web3j.abi.datatypes.Utf8String.class,
                        org.web3j.abi.Utils.typeMap(_userIds, org.web3j.abi.datatypes.Utf8String.class))), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> setAuctionToNotPurchasable(
            List<String> _contentIds) {
        final Function function = new Function(
                FUNC_SETAUCTIONTONOTPURCHASABLE, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicArray<org.web3j.abi.datatypes.Utf8String>(
                        org.web3j.abi.datatypes.Utf8String.class,
                        org.web3j.abi.Utils.typeMap(_contentIds, org.web3j.abi.datatypes.Utf8String.class))), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> updateAverageWeeklyViewers(
            List<ViewerUpdate> _updates) {
        final Function function = new Function(
                FUNC_UPDATEAVERAGEWEEKLYVIEWERS, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicArray<ViewerUpdate>(ViewerUpdate.class, _updates)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> updatePersonalWallets(
            List<WalletUpdate> _updates) {
        final Function function = new Function(
                FUNC_UPDATEPERSONALWALLETS, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicArray<WalletUpdate>(WalletUpdate.class, _updates)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<String> warChestAccessKey(String contentCreatorId) {
        final Function function = new Function(FUNC_WARCHESTACCESSKEY, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.Utf8String(contentCreatorId)), 
                Arrays.<TypeReference<?>>asList(new TypeReference<Utf8String>() {}));
        return executeRemoteCallSingleValueReturn(function, String.class);
    }

    public RemoteFunctionCall<TransactionReceipt> watchNowPayLater(
            List<WatchNowPayLaterRequest> _requests) {
        final Function function = new Function(
                FUNC_WATCHNOWPAYLATER, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicArray<WatchNowPayLaterRequest>(WatchNowPayLaterRequest.class, _requests)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public RemoteFunctionCall<TransactionReceipt> watchNowPayLaterPayments(
            List<PaymentPlanCredentials> _keys) {
        final Function function = new Function(
                FUNC_WATCHNOWPAYLATERPAYMENTS, 
                Arrays.<Type>asList(new org.web3j.abi.datatypes.DynamicArray<PaymentPlanCredentials>(PaymentPlanCredentials.class, _keys)), 
                Collections.<TypeReference<?>>emptyList());
        return executeRemoteCallTransaction(function);
    }

    public static InterfaceService load(String contractAddress, Web3j web3j,
            Credentials credentials, ContractGasProvider contractGasProvider) {
        return new InterfaceService(contractAddress, web3j, credentials, contractGasProvider);
    }

    public static InterfaceService load(String contractAddress, Web3j web3j,
            TransactionManager transactionManager, ContractGasProvider contractGasProvider) {
        return new InterfaceService(contractAddress, web3j, transactionManager, contractGasProvider);
    }

    public static RemoteCall<InterfaceService> deploy(Web3j web3j, Credentials credentials,
            ContractGasProvider contractGasProvider, String _auctionAddress, String _channelAddress,
            String _warChestAddress) {
        String encodedConstructor = FunctionEncoder.encodeConstructor(Arrays.<Type>asList(new org.web3j.abi.datatypes.Address(160, _auctionAddress), 
                new org.web3j.abi.datatypes.Address(160, _channelAddress), 
                new org.web3j.abi.datatypes.Address(160, _warChestAddress)));
        return deployRemoteCall(InterfaceService.class, web3j, credentials, contractGasProvider, getDeploymentBinary(), encodedConstructor);
    }

    public static RemoteCall<InterfaceService> deploy(Web3j web3j,
            TransactionManager transactionManager, ContractGasProvider contractGasProvider,
            String _auctionAddress, String _channelAddress, String _warChestAddress) {
        String encodedConstructor = FunctionEncoder.encodeConstructor(Arrays.<Type>asList(new org.web3j.abi.datatypes.Address(160, _auctionAddress), 
                new org.web3j.abi.datatypes.Address(160, _channelAddress), 
                new org.web3j.abi.datatypes.Address(160, _warChestAddress)));
        return deployRemoteCall(InterfaceService.class, web3j, transactionManager, contractGasProvider, getDeploymentBinary(), encodedConstructor);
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

    public static class PaymentRequest extends DynamicStruct {
        public String channelId;

        public String contentCreatorId;

        public String contentId;

        public BigInteger pricePerViewer;

        public PaymentRequest(String channelId, String contentCreatorId, String contentId,
                BigInteger pricePerViewer) {
            super(new org.web3j.abi.datatypes.Utf8String(channelId), 
                    new org.web3j.abi.datatypes.Utf8String(contentCreatorId), 
                    new org.web3j.abi.datatypes.Utf8String(contentId), 
                    new org.web3j.abi.datatypes.generated.Uint256(pricePerViewer));
            this.channelId = channelId;
            this.contentCreatorId = contentCreatorId;
            this.contentId = contentId;
            this.pricePerViewer = pricePerViewer;
        }

        public PaymentRequest(Utf8String channelId, Utf8String contentCreatorId,
                Utf8String contentId, Uint256 pricePerViewer) {
            super(channelId, contentCreatorId, contentId, pricePerViewer);
            this.channelId = channelId.getValue();
            this.contentCreatorId = contentCreatorId.getValue();
            this.contentId = contentId.getValue();
            this.pricePerViewer = pricePerViewer.getValue();
        }
    }

    public static class ReturnBidsRequest extends DynamicStruct {
        public String contentId;

        public List<String> userIds;

        public ReturnBidsRequest(String contentId, List<String> userIds) {
            super(new org.web3j.abi.datatypes.Utf8String(contentId), 
                    new org.web3j.abi.datatypes.DynamicArray<org.web3j.abi.datatypes.Utf8String>(
                            org.web3j.abi.datatypes.Utf8String.class,
                            org.web3j.abi.Utils.typeMap(userIds, org.web3j.abi.datatypes.Utf8String.class)));
            this.contentId = contentId;
            this.userIds = userIds;
        }

        public ReturnBidsRequest(Utf8String contentId,
                @Parameterized(type = Utf8String.class) DynamicArray<Utf8String> userIds) {
            super(contentId, userIds);
            this.contentId = contentId.getValue();
            this.userIds = userIds.getValue().stream().map(v -> v.getValue()).collect(Collectors.toList());
        }
    }

    public static class RefundRequest extends DynamicStruct {
        public String contentCreatorId;

        public String contentId;

        public String channelId;

        public RefundRequest(String contentCreatorId, String contentId, String channelId) {
            super(new org.web3j.abi.datatypes.Utf8String(contentCreatorId), 
                    new org.web3j.abi.datatypes.Utf8String(contentId), 
                    new org.web3j.abi.datatypes.Utf8String(channelId));
            this.contentCreatorId = contentCreatorId;
            this.contentId = contentId;
            this.channelId = channelId;
        }

        public RefundRequest(Utf8String contentCreatorId, Utf8String contentId,
                Utf8String channelId) {
            super(contentCreatorId, contentId, channelId);
            this.contentCreatorId = contentCreatorId.getValue();
            this.contentId = contentId.getValue();
            this.channelId = channelId.getValue();
        }
    }

    public static class ViewerUpdate extends DynamicStruct {
        public String channelId;

        public BigInteger newAverageWeeklyViewers;

        public ViewerUpdate(String channelId, BigInteger newAverageWeeklyViewers) {
            super(new org.web3j.abi.datatypes.Utf8String(channelId), 
                    new org.web3j.abi.datatypes.generated.Uint256(newAverageWeeklyViewers));
            this.channelId = channelId;
            this.newAverageWeeklyViewers = newAverageWeeklyViewers;
        }

        public ViewerUpdate(Utf8String channelId, Uint256 newAverageWeeklyViewers) {
            super(channelId, newAverageWeeklyViewers);
            this.channelId = channelId.getValue();
            this.newAverageWeeklyViewers = newAverageWeeklyViewers.getValue();
        }
    }

    public static class WalletUpdate extends DynamicStruct {
        public String userId;

        public String newPersonalWallet;

        public WalletUpdate(String userId, String newPersonalWallet) {
            super(new org.web3j.abi.datatypes.Utf8String(userId), 
                    new org.web3j.abi.datatypes.Address(160, newPersonalWallet));
            this.userId = userId;
            this.newPersonalWallet = newPersonalWallet;
        }

        public WalletUpdate(Utf8String userId, Address newPersonalWallet) {
            super(userId, newPersonalWallet);
            this.userId = userId.getValue();
            this.newPersonalWallet = newPersonalWallet.getValue();
        }
    }

    public static class WatchNowPayLaterRequest extends DynamicStruct {
        public String channelId;

        public String contentCreatorId;

        public String contentId;

        public BigInteger pricePerViewer;

        public BigInteger paymentIncrements;

        public WatchNowPayLaterRequest(String channelId, String contentCreatorId, String contentId,
                BigInteger pricePerViewer, BigInteger paymentIncrements) {
            super(new org.web3j.abi.datatypes.Utf8String(channelId), 
                    new org.web3j.abi.datatypes.Utf8String(contentCreatorId), 
                    new org.web3j.abi.datatypes.Utf8String(contentId), 
                    new org.web3j.abi.datatypes.generated.Uint256(pricePerViewer), 
                    new org.web3j.abi.datatypes.generated.Uint8(paymentIncrements));
            this.channelId = channelId;
            this.contentCreatorId = contentCreatorId;
            this.contentId = contentId;
            this.pricePerViewer = pricePerViewer;
            this.paymentIncrements = paymentIncrements;
        }

        public WatchNowPayLaterRequest(Utf8String channelId, Utf8String contentCreatorId,
                Utf8String contentId, Uint256 pricePerViewer, Uint8 paymentIncrements) {
            super(channelId, contentCreatorId, contentId, pricePerViewer, paymentIncrements);
            this.channelId = channelId.getValue();
            this.contentCreatorId = contentCreatorId.getValue();
            this.contentId = contentId.getValue();
            this.pricePerViewer = pricePerViewer.getValue();
            this.paymentIncrements = paymentIncrements.getValue();
        }
    }

    public static class PaymentPlanCredentials extends DynamicStruct {
        public String channelId;

        public String contentId;

        public PaymentPlanCredentials(String channelId, String contentId) {
            super(new org.web3j.abi.datatypes.Utf8String(channelId), 
                    new org.web3j.abi.datatypes.Utf8String(contentId));
            this.channelId = channelId;
            this.contentId = contentId;
        }

        public PaymentPlanCredentials(Utf8String channelId, Utf8String contentId) {
            super(channelId, contentId);
            this.channelId = channelId.getValue();
            this.contentId = contentId.getValue();
        }
    }
}
