package com.athena;


import com.athena.SmartContracts.AuctionService.AuctionSmartContract;
import com.athena.SmartContracts.ChannelService.ChannelSmartContract;
import com.athena.SmartContracts.EIP7702BatchExecutor.EIP7702BatchExecutor;
import com.athena.SmartContracts.InterfaceService.InterfaceService;
import com.athena.SmartContracts.MultiSendCallOnly.MultiSendCallOnly;
import com.athena.SmartContracts.PayToRankUpService.PayToRankUpSmartContract;
import com.athena.SmartContracts.TestManaContract.TestManaContract;
import com.athena.SmartContracts.WarChestService.WarChestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;
import org.web3j.crypto.Credentials;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.http.HttpService;
import org.web3j.tx.gas.StaticGasProvider;

import java.io.IOException;
import java.math.BigInteger;
import java.util.*;


@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevEnvBootUpSeq implements CommandLineRunner {
    @Value("${private.key.company:}")
    private String privateKeyCompany;

    @Value("${private.key.one}")
    private String privateKeyOne;

    @Value("${private.key.two}")
    private String privateKeyTwo;

    @Value("${private.key.three}")
    private String privateKeyThree;

    @Value("${private.key.four}")
    private String privateKeyFour;

    @Value("${private.key.five}")
    private String privateKeyFive;

    @Value("${private.key.six}")
    private String privateKeySix;

    @Value("${contract.auction.address}")
    private String auctionAddress;

    @Value("${contract.channel.address}")
    private String channelAddress;

    @Value("${contract.warchest.address}")
    private String warchestAddress;

    @Value("${contract.multiSend.address}")
    private String multiSendAddress;

    @Value("${contract.interface.address}")
    private String interfaceAddress;

    @Value("${contract.payToRankUp.address}")
    private String payToRankUpAddress;

    @Value("${contract.testMana.address}")
    private String testManaAddress;

    @Value("${contract.EIP7702BatchExecutor.address}")
    private String EIP7702BatchExecutorAddress;

    private final Web3j web3j = Web3j.build(new HttpService());
    private final TutorialService tutorialService;
    private final Environment environment;
    private final MongoTemplate mongoTemplate;

    @Override
    public void run(String... args) {
        String activeProfile = environment.getProperty("spring.profiles.active");
        if ("prod".equalsIgnoreCase(activeProfile)) {
            return;
        }

        Thread.startVirtualThread(() -> {
            try {
                executeInteractiveCli();
            } catch (Exception e) {
                System.err.println("Error in Dev Environment boot sequence: " + e.getMessage());
            }
        });
    }

    private void executeInteractiveCli() throws IOException {
        try { Thread.sleep(500); } catch (InterruptedException ignored) {}

        System.out.println("\n=============================================");
        System.out.println("SpringBoot Application Boot Up Successful");
        System.out.println("=============================================\n");

        if (areAllContractsValid()) {
            System.out.println("Choose an option:");
            System.out.println("1) Deploy smart contracts");
            System.out.println("2) Wipe database");
            System.out.println("3) Start tutorial");
            System.out.print("Enter choice: ");

            Scanner scanner = new Scanner(System.in);
            if (scanner.hasNextInt()) {
                int choice = scanner.nextInt();
                if (choice == 1) {
                    deployContracts();
                } else if (choice == 2) {
                    deleteDatabase();
                } else if (choice == 3) {
                    System.out.println("\nStarting tutorial\n");
                    tutorialService.tutorial();
                } else {
                    System.out.println("Not an option");
                }
            }
        } else {
            Scanner scanner = new Scanner(System.in);
            System.out.print("Would you like to deploy the smart contracts (Y/n): ");
            String input = scanner.nextLine().trim();
            if (!input.equalsIgnoreCase("y")) {
                System.out.println("Skipping contract deployment.");
                return;
            }
            deployContracts();
        }
    }

    private void deleteDatabase() {
        mongoTemplate.getDb().drop();
        System.out.println("Database completely wiped.");
        System.exit(0);
    }

    private void deployContracts() {
        if (!isCompanyKeysValid()) {
            System.out.println("Error: Company private key in 'application-dev.properties' is missing or empty!");
            System.out.println("Assign a private key to 'private.key.company' and reload application to try again.");
            return;
        }
        if (!areAllPrivateKeysValid()) {
            System.out.println("Error: One or more private keys in 'application-dev.properties' are missing or empty!");
            System.out.println("Assign missing private key(s) and reload application to try again.");
            return;
        }
        System.out.println("\nDeploying smart contracts...");
        var companyCredentials = Credentials.create(privateKeyCompany);
        BigInteger gasPrice;
        try {
            gasPrice = web3j.ethGasPrice().send().getGasPrice().multiply(BigInteger.valueOf(110)).divide(BigInteger.valueOf(100));
        } catch (IOException e) {
            gasPrice = BigInteger.valueOf(240_000_000_000L);
        }
        BigInteger gasLimit = BigInteger.valueOf(20_000_000L);
        List<String> _authorizedAddresses = new ArrayList<>();
        _authorizedAddresses.add(Credentials.create(privateKeyOne).getAddress());
        _authorizedAddresses.add(Credentials.create(privateKeyTwo).getAddress());
        _authorizedAddresses.add(Credentials.create(privateKeyThree).getAddress());
        _authorizedAddresses.add(Credentials.create(privateKeyFour).getAddress());
        _authorizedAddresses.add(Credentials.create(privateKeyFive).getAddress());
        _authorizedAddresses.add(Credentials.create(privateKeySix).getAddress());
        TestManaContract testManaContract;
        try {
            testManaContract = TestManaContract.deploy(web3j, companyCredentials, new StaticGasProvider(gasPrice, gasLimit)).send();
        } catch (Exception e) {
            System.out.println("Error: Failed to load Test Mana Contract");
            return;
        }
        System.out.println("Test Mana Contract deployed.");
        System.out.println("Deploying Auction Service Contract...");
        AuctionSmartContract auctionSmartContractContract;
        try {
            auctionSmartContractContract = AuctionSmartContract.deploy(web3j, companyCredentials, new StaticGasProvider(gasPrice, gasLimit), testManaContract.getContractAddress()).send();
        } catch (Exception e) {
            System.out.println("Error: Failed to deploy Auction Service Contract");
            return;
        }
        System.out.println("Auction Service Contract deployed.");
        System.out.println("Deploying Channel Service Contract...");
        ChannelSmartContract channelSmartContractContract;
        try {
            channelSmartContractContract = ChannelSmartContract.deploy(web3j, companyCredentials, new StaticGasProvider(gasPrice, gasLimit), testManaContract.getContractAddress()).send();
        } catch (Exception e) {
            System.out.println("Error: Failed to deploy Channel Service Contract");
            return;
        }

        System.out.println("Channel Service Contract deployed.");
        System.out.println("Deploying WarChest Service Contract...");
        WarChestService warChestServiceContract;
        try {
           warChestServiceContract = WarChestService.deploy(web3j, companyCredentials, new StaticGasProvider(gasPrice, gasLimit), channelSmartContractContract.getContractAddress(), testManaContract.getContractAddress()).send();
        } catch (Exception e) {
            System.out.println("Error: Failed to deploy WarChest Service Contract");
            return;
        }
        System.out.println("WarChest Service Contract deployed.");
        System.out.println("Connecting WarChest and Channel Service Contracts...");
        try {
          channelSmartContractContract.setWarChestServiceAddress(warChestServiceContract.getContractAddress()).send();
        } catch (Exception e) {
            System.out.println("Error: Failed to connect WarChest and Channel Service Contracts");
            return;
        }
        System.out.println("Connection Successful.");
        System.out.println("Deploying Interface Module Contract...");
        InterfaceService interfaceService;
        try {
            interfaceService = InterfaceService.deploy(
                    web3j,
                    companyCredentials,
                    new StaticGasProvider(gasPrice, gasLimit),
                    auctionSmartContractContract.getContractAddress(),
                    channelSmartContractContract.getContractAddress(),
                    warChestServiceContract.getContractAddress()
            ).send();
        } catch (Exception e) {
            System.out.println("Error: Failed to deploy Interface Contract");
            return;
        }
        System.out.println("Interface Contract deployed.");
        System.out.println("Adding authorized addresses to Interface Contract...");
        for(String address: _authorizedAddresses){
            try {
                interfaceService.addAuthorizedAddress(address).send();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        System.out.println("Authorized addresses added.");
        System.out.println("Deploying MultiCall Contract...");
        MultiSendCallOnly multiSendCallOnly;
        try {
            multiSendCallOnly = MultiSendCallOnly.deploy(
                    web3j,
                    companyCredentials,
                    new StaticGasProvider(gasPrice, gasLimit)
            ).send();
        } catch (Exception e) {
            System.out.println("Error: Failed to deploy MultiCall Contract");
            return;
        }
        System.out.println("MultiCall Contract deployed.");
        System.out.println("Adding authorized addresses to MultiCall Contract...");
        for(String address: _authorizedAddresses){
            try {
                multiSendCallOnly.addAuthorizedAddress(address).send();
                
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        System.out.println("Authorized addresses added.");
        System.out.println("Deploying PayToRankUp Contract...");
        PayToRankUpSmartContract payToRankUpService;
        try {
            payToRankUpService = PayToRankUpSmartContract.deploy(
                    web3j,
                    companyCredentials,
                    new StaticGasProvider(gasPrice, gasLimit),
                    testManaContract.getContractAddress()
            ).send();
        } catch (Exception e) {
            System.out.println("Error: Failed to deploy PayToRankUp Contract");
            return;
        }
        System.out.println("PayToRankUp Contract deployed.");
        System.out.println("Deploying EIP7702BatchExecutor Contract...");
        EIP7702BatchExecutor eip7702BatchExecutor;
        try {
            eip7702BatchExecutor = EIP7702BatchExecutor.deploy(
                    web3j,
                    companyCredentials,
                    new StaticGasProvider(gasPrice, gasLimit)
            ).send();
        } catch (Exception e) {
            System.out.println("Error: Failed to deploy EIP7702BatchExecutor Contract");
            return;
        }
        System.out.println("EIP7702BatchExecutor Contract deployed.");
        System.out.println("Completing Final Step...");
        try {
            auctionSmartContractContract.addOverseer(interfaceService.getContractAddress()).send();
            channelSmartContractContract.addOverseer(interfaceService.getContractAddress()).send();
            warChestServiceContract.addOverseer(interfaceService.getContractAddress()).send();
            interfaceService.addAuthorizedAddress(multiSendCallOnly.getContractAddress()).send();
        } catch (Exception e){
            System.out.println("Error: Final Step Failed");
            return;
        }
        System.out.println("All Contracts Successfully Deployed.");
        System.out.println(dashedLine());
        System.out.println("Copy Into 'application-dev.properties'");
        System.out.println("contract.auction.address=" + auctionSmartContractContract.getContractAddress());
        System.out.println("contract.channel.address=" + channelSmartContractContract.getContractAddress());
        System.out.println("contract.warchest.address=" + warChestServiceContract.getContractAddress());
        System.out.println("contract.multiSend.address=" + multiSendCallOnly.getContractAddress());
        System.out.println("contract.interface.address=" + interfaceService.getContractAddress());
        System.out.println("contract.payToRankUp.address=" + payToRankUpService.getContractAddress());
        System.out.println("contract.testMana.address=" + testManaContract.getContractAddress());
        System.out.println("contract.EIP7702BatchExecutor.address=" + eip7702BatchExecutor.getContractAddress() + "\n");
        System.out.println(dashedLine());
        System.out.println("Copy Into Angular 'environment.ts' file");
        System.out.println("    Contract_Auction_Address: " + "'" + auctionSmartContractContract.getContractAddress() + "',");
        System.out.println("    Contract_Channel_Address: " + "'" + channelSmartContractContract.getContractAddress() + "',");
        System.out.println("    Contract_Warchest_Address: " + "'" + warChestServiceContract.getContractAddress() + "',");
        System.out.println("    Contract_Decentraland_Mana_Address: " + "'" + testManaContract.getContractAddress() + "',");
        System.out.println("    Contract_Pay_To_Rank_Up_Address: " + "'" + payToRankUpService.getContractAddress() + "',");
        System.out.println("    Contract_EIP7702BatchExecutor_Address: " + "'" + eip7702BatchExecutor.getContractAddress() + "',");
        System.out.println("    Noirelic_Address: " + "'" + companyCredentials.getAddress() + "',");
        System.out.println(dashedLine());
        System.out.println("Rerun Springboot Application with 'application-dev.properties' changes");
    }

    private boolean isCompanyKeysValid() {
        return privateKeyCompany != null && !privateKeyCompany.isEmpty();
    }

    private boolean areAllPrivateKeysValid() {
        return privateKeyOne != null && !privateKeyOne.isEmpty() &&
                privateKeyTwo != null && !privateKeyTwo.isEmpty() &&
                privateKeyThree != null && !privateKeyThree.isEmpty() &&
                privateKeyFour != null && !privateKeyFour.isEmpty() &&
                privateKeyFive != null && !privateKeyFive.isEmpty() &&
                privateKeySix != null && !privateKeySix.isEmpty();
    }

    private boolean areAllContractsValid() {
        return auctionAddress != null && !auctionAddress.isEmpty() &&
                channelAddress != null && !channelAddress.isEmpty() &&
                warchestAddress != null && !warchestAddress.isEmpty() &&
                multiSendAddress != null && !multiSendAddress.isEmpty() &&
                interfaceAddress != null && !interfaceAddress.isEmpty() &&
                testManaAddress != null && !testManaAddress.isEmpty() &&
                payToRankUpAddress != null && !payToRankUpAddress.isEmpty() &&
                EIP7702BatchExecutorAddress != null && !EIP7702BatchExecutorAddress.isEmpty();
    }



    private String dashedLine()
    {
        return "-".repeat(40) +
                System.lineSeparator();
    }

}
