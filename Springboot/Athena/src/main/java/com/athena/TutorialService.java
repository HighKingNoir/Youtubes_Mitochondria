package com.athena;

import com.athena.DTO.*;
import com.athena.Exception.SivantisException;
import com.athena.Modal.Blockchain.BlockchainInteractionStatusEnum;
import com.athena.Modal.Blockchain.SivantisContractLogs;
import com.athena.Modal.Channel.Channel;
import com.athena.Modal.Channel.ChannelStatus;
import com.athena.Modal.Channel.StreamerInfo;
import com.athena.Modal.Channel.Subscription;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Content.ContentEnum;
import com.athena.Modal.Message.Message;
import com.athena.Modal.Message.MessageEnum;
import com.athena.Modal.PayLater;
import com.athena.Modal.Payment.Payment;
import com.athena.Modal.TournamentEntry.TournamentEntry;
import com.athena.Modal.User.Role;

import com.athena.Modal.User.Users;
import com.athena.Modal.WatchNowPayLater.WatchNowPayLater;
import com.athena.Services.*;
import com.athena.SmartContracts.AuctionService.AuctionSmartContract;
import com.athena.SmartContracts.ChannelService.ChannelSmartContract;
import com.athena.SmartContracts.EIP7702BatchExecutor.EIP7702BatchExecutor;
import com.athena.SmartContracts.TestManaContract.TestManaContract;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Collation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.web3j.abi.datatypes.Function;
import org.web3j.crypto.*;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.methods.response.EthSendTransaction;
import org.web3j.protocol.http.HttpService;
import org.web3j.rlp.RlpEncoder;
import org.web3j.rlp.RlpList;
import org.web3j.rlp.RlpString;
import org.web3j.rlp.RlpType;
import org.web3j.tx.gas.StaticGasProvider;
import org.web3j.utils.Numeric;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import java.util.stream.Collectors;


@Slf4j
@Service
@RequiredArgsConstructor
public class TutorialService {
    @Value("${private.key.company:}")
    private String privateKeyCompany;

    @Value("${contract.channel.address}")
    private String ChannelAddress;
    @Value("${contract.auction.address}")
    private String AuctionAddress;
    @Value("${contract.testMana.address}")
    private String TestManaContractAddress;
    @Value("${contract.EIP7702BatchExecutor.address}")
    private String batchExecutorContractAddress;


    private final JwtService jwtService;
    private final ChannelService channelService;
    private final MongoDBService mongoDBService;
    private final MessageService messageService;
    private final PasswordEncoder passwordEncoder;
    private final ManaPriceService manaPriceService;
    private final CredentialsService credentialsService;
    private final MultiSendHelperService multiSendHelperService;
    private final ContractServiceInterface contractServiceInterface;
    private final ServerSideMultiSendContractService serverSideMultiSendContractService;

    private final Web3j web3j = Web3j.build(new HttpService());

    private final S3Client s3Client;
    private final String bucketName = "sivantis-images";

    @Value("${s3.endpoint:}")
    private String s3Endpoint;

    private static final Scanner scanner = new Scanner(System.in);

    private final int multiplier = 50;

    public void tutorial() {
        String adminId = step("Setting Admin Account",
                "This step creates the admin account, which will have full permissions to manage the system. Username: admin, Password: Admin#123.",
                "Creating "+ multiplier +" users", this::createAdminAccount);

        List<String> userIds = step("Creating "+ multiplier +" Users", "You can log into any of these accounts using Username: user'N', Password: User#123, where 'N' is any number between 0-" + multiplier + ".", "Creating "+ multiplier +" Channels", this::createUsers);
        List<String> channelIds = step("Creating "+ multiplier +" Channels", "Channel are used to purchase Short Films, Movies, Sports, and Concerts.", "Approving "+ multiplier +" Channels", () -> createChannels(userIds, adminId));
        step(
                "Approving "+ multiplier +" Channels",
                "This step adds those channels to the blockchain.",
                "Creating "+ multiplier +" Videos",
                () -> approveChannels(channelIds)
        );

        List<String> videoIds = step(
                "Creating "+ multiplier +" Videos",
                "Attribution - Joshua Rawson-Harris",
                "Funding Channels",
                () -> createVideos(adminId)
        );

        step(
                "Funding Channels",
                "This step adds Test Mana to all the channels.",
                "Purchasing Videos",
                () -> fundChannels(channelIds)
        );

        step(
                "Purchasing Videos",
                "This step populates each video with buyers.",
                "Daily Check Up",
                () -> purchaseContent(userIds)
        );

        step(
                "Daily Check Up",
                "This step simulates the day before your release date. This is where you share access to your video with the buyers.",
                "Daily Check Up 2",
                () -> {
                    List<Content> releaseEmailsContent = mongoDBService.find(new Query(Criteria.where("_id").in(videoIds)), Content.class);
                    serverSideMultiSendContractService.releaseEmailsMultiCall(releaseEmailsContent);
                }
        );

        step(
                "Daily Check Up 2",
                "This step simulates two days after your release date. This is where you'll get paid for Auctions and the ability to rank up.",
                "End of Tutorial",
                () -> {
                    List<Content> allContent = mongoDBService.find(new Query(Criteria.where("_id").in(videoIds)), Content.class);
                    messageService.sentVideo(allContent);

                    Query messageQuery = new Query(Criteria.where("messageEnum").is(MessageEnum.YoutubeEmails));
                    Update messageUpdate = new Update().set("hasRead", true);
                    mongoDBService.updateMulti(messageQuery, messageUpdate, Message.class);

                    int batchSize = 100;
                    for (int i = 0; i < allContent.size(); i += batchSize) {
                        List<Content> batch = allContent.subList(i, Math.min(i + batchSize, allContent.size()));
                        serverSideMultiSendContractService.successfulVideoMultiCall(batch);
                    }
                }
        );

        System.out.println("\n End of Tutorial");
    }

    private void waitForEnter() {
        System.out.print("\nPress ENTER to continue or type 'q' + ENTER to exit...");
        System.out.flush();

        try {
            String input = scanner.nextLine().trim();

            // Check if user pressed ESC code (\u001B), typed 'q'
            if (input.contains("\u001B") || input.equalsIgnoreCase("q")) {
                System.out.println("\nExiting tutorial...");
                executeInteractiveCli();
            }
        } catch (IOException e) {
            System.err.println("Error reading console input: " + e.getMessage());
        }

    }

    private void executeInteractiveCli() throws IOException {
        try { Thread.sleep(500); } catch (InterruptedException ignored) {}
        System.out.println("Choose an option:");
        System.out.println("1) Restart tutorial");
        System.out.println("2) Wipe database");
        System.out.print("Enter choice: ");

        Scanner scanner = new Scanner(System.in);
        if (scanner.hasNextInt()) {
            int choice = scanner.nextInt();
            if (choice == 1) {
                System.out.println("\nRestarting tutorial\n");
                tutorial();
            } else if (choice == 2) {
                deleteDatabase();
            } else {
                System.out.println("Not an option");
            }
        }
    }

    private final MongoTemplate mongoTemplate;
    private void deleteDatabase() {
        mongoTemplate.getDb().drop();
        System.out.println("Database completely wiped.");
        System.exit(0);
    }

    private <T> T step(String title, String description, String next, Supplier<T> action) {
        System.out.println("\n=== " + title + " ===");
        System.out.println("Description: " + description);
        System.out.println("Next Step: " + next);
        T result = action.get();
        waitForEnter();
        return result;
    }

    private void step(String title, String description, String next, Runnable action) {
        System.out.println("\n=== " + title + " ===");
        System.out.println("Description: " + description);
        System.out.println("Next Step: " + next);
        action.run();
        waitForEnter();
    }

    private void purchaseContent( List<String> userIds) {
        BigInteger gasPrice;
        BigInteger gasLimit = BigInteger.valueOf(5000000L);
        try {
            gasPrice = web3j.ethGasPrice().send().getGasPrice();
        } catch (IOException e) {
            gasPrice = BigInteger.valueOf(40000000000L);
        }
        var swap = true;

        var credentials = Credentials.create(privateKeyCompany);
        String userEoaAddress = credentials.getAddress();

        var auctionServiceContract = AuctionSmartContract.load(AuctionAddress, web3j, credentials, new StaticGasProvider(gasPrice, gasLimit));
        var testManaContract = TestManaContract.load(TestManaContractAddress, web3j, credentials, new StaticGasProvider(gasPrice, gasLimit));
        var batchExecutor = EIP7702BatchExecutor.load(userEoaAddress, web3j, credentials, new StaticGasProvider(gasPrice, gasLimit));
        var allContent = mongoDBService.findAll(Content.class);
        var allChannels = mongoDBService.findAll(Channel.class);
        int channelPointer = 0;

        List<EIP7702BatchExecutor.Call> allAuctionCalls = new ArrayList<>();
        for (Content content: allContent){
            if (isAuction(content.getContentType())){
                for (String userId: userIds){
                    int randomCost = ThreadLocalRandom.current().nextInt(60, 100);
                    var manaPrice = manaPriceService.latestValue;
                    BigDecimal dollarAmount = BigDecimal.valueOf(randomCost);
                    BigDecimal manaAmountInWei = dollarAmount.multiply(BigDecimal.TEN.pow(18)).divide(BigDecimal.valueOf(manaPrice), 0, RoundingMode.DOWN);
                    try {
                        String approveDataEncoded = testManaContract.approve(
                                auctionServiceContract.getContractAddress(),
                                manaAmountInWei.toBigInteger()
                        ).encodeFunctionCall();

                        byte[] approveDataBytes = Numeric.hexStringToByteArray(approveDataEncoded);

                        String placeBidDataEncoded = auctionServiceContract.placeBid(
                                content.getContentId(),
                                userId,
                                manaAmountInWei.toBigInteger()
                        ).encodeFunctionCall();

                        byte[] placeBidDataBytes = Numeric.hexStringToByteArray(placeBidDataEncoded);

                        allAuctionCalls.add(new EIP7702BatchExecutor.Call(
                                testManaContract.getContractAddress(),
                                BigInteger.ZERO,
                                approveDataBytes
                        ));

                        allAuctionCalls.add(new EIP7702BatchExecutor.Call(
                                auctionServiceContract.getContractAddress(),
                                BigInteger.ZERO,
                                placeBidDataBytes
                        ));
                    } catch (Exception e) {
                        System.err.println("Failed to execute EIP-7702 batch for user " + userId + ": " + e.getMessage());
                    }
                }
            }
            else {
                int buyerCount = Math.min(50, allChannels.size());

                for (int i = 0; i < buyerCount; i++) {
                    Channel channel = allChannels.get(channelPointer % allChannels.size());
                    channelPointer++;

                    Query query = new Query(Criteria.where("_id").is(channel.getOwnerId()));
                    Users channelOwner = mongoDBService.findOne(query, Users.class);
                    String channelOwnerJWT = jwtService.generateToken(channelOwner);

                    if (swap) {
                        payForContent(channel.getChannelId(), content.getContentId(), channelOwnerJWT);
                    } else {
                        watchNowPayLater(channel.getChannelId(), content.getContentId(), channelOwnerJWT);
                    }
                }

                swap = !swap;
            }
        }

        try {
            int CHUNK_SIZE = 40;
            BigInteger chainId = web3j.ethChainId().send().getChainId();
            BigInteger currentGasPrice = web3j.ethGasPrice().send().getGasPrice();
            BigInteger maxPriorityFeePerGas = BigInteger.valueOf(2_000_000_000L);
            BigInteger maxFeePerGas = currentGasPrice.add(maxPriorityFeePerGas);

            for (int i = 0; i < allAuctionCalls.size(); i += CHUNK_SIZE) {
                BigInteger nonce = web3j.ethGetTransactionCount(
                        userEoaAddress,
                        DefaultBlockParameterName.PENDING
                ).send().getTransactionCount();

                List<EIP7702BatchExecutor.Call> chunk = allAuctionCalls.subList(i, Math.min(i + CHUNK_SIZE, allAuctionCalls.size()));
                String executePayload = batchExecutor.execute(chunk, BigInteger.ZERO).encodeFunctionCall();

                RawTransaction rawTransaction = RawTransaction.createTransaction(
                        chainId.longValue(),
                        nonce,
                        gasLimit,
                        userEoaAddress,
                        BigInteger.ZERO,
                        executePayload,
                        maxPriorityFeePerGas,
                        maxFeePerGas
                );

                byte[] signedMessage = TransactionEncoder.signMessage(rawTransaction, credentials);

                // 4. Send transaction & Explicitly check RPC response for errors
                EthSendTransaction response = web3j.ethSendRawTransaction(Numeric.toHexString(signedMessage)).send();

                if (response.hasError()) {
                    System.err.println("RPC Submission Failed for nonce " + nonce + ": " + response.getError().getMessage());
                    break; // Stop loop if RPC rejected the transaction
                }
                try {
                    Thread.sleep(250);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Thread was interrupted while waiting for Anvil tx mining", e);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("EIP-7702 Batch Bidding Execution Failed", e);
        }

    }

    private void watchNowPayLater(String channelId, String contentId, String JWT) {
        WatchNowPayLaterRequest watchNowPayLaterRequest =  new WatchNowPayLaterRequest(channelId, contentId, 4);
        channelService.watchNowPayLater(watchNowPayLaterRequest, JWT);
    }

    private void payForContent(String channelId, String contentId, String JWT){
        ChannelPaymentRequest channelPaymentRequest =  new ChannelPaymentRequest(channelId, contentId);
        channelService.payForContent(channelPaymentRequest, JWT);
    }

    private void fundChannels(List<String> channelIds) {
        var credentials = Credentials.create(privateKeyCompany);
        String userEoaAddress = credentials.getAddress();

        var channelServiceContract = ChannelSmartContract.load(ChannelAddress, web3j, credentials, new StaticGasProvider(BigInteger.ONE, BigInteger.ONE));
        var testManaContract = TestManaContract.load(TestManaContractAddress, web3j, credentials, new StaticGasProvider(BigInteger.ONE, BigInteger.ONE));
        var batchExecutor = EIP7702BatchExecutor.load(userEoaAddress, web3j, credentials, new StaticGasProvider(BigInteger.ONE, BigInteger.ONE));

        var manaAmount = BigInteger.valueOf(999999999999999999L).multiply(BigInteger.valueOf(10000000L));
        BigInteger gasLimit = BigInteger.valueOf(10000000L);

        try {
            BigInteger chainId = web3j.ethChainId().send().getChainId();
            BigInteger currentGasPrice = web3j.ethGasPrice().send().getGasPrice();
            BigInteger maxPriorityFeePerGas = BigInteger.valueOf(2_000_000_000L);
            BigInteger maxFeePerGas = currentGasPrice.add(maxPriorityFeePerGas);

            // 1. Check if the EOA already has EIP-7702 delegation code set on-chain
            String eoaCode = web3j.ethGetCode(userEoaAddress, DefaultBlockParameterName.LATEST).send().getCode();
            boolean isDelegated = eoaCode != null && !eoaCode.equalsIgnoreCase("0x") && !eoaCode.equalsIgnoreCase("0x0");

            int CHUNK_SIZE = 20;
            for (int i = 0; i < channelIds.size(); i += CHUNK_SIZE) {
                List<String> chunk = channelIds.subList(i, Math.min(i + CHUNK_SIZE, channelIds.size()));

                List<EIP7702BatchExecutor.Call> chunkCalls = new ArrayList<>();
                for (String channelId : chunk) {
                    String approveData = testManaContract.approve(channelServiceContract.getContractAddress(), manaAmount).encodeFunctionCall();
                    String fundData = channelServiceContract.fundChannel(channelId, manaAmount).encodeFunctionCall();

                    chunkCalls.add(new EIP7702BatchExecutor.Call(testManaContract.getContractAddress(), BigInteger.ZERO, Numeric.hexStringToByteArray(approveData)));
                    chunkCalls.add(new EIP7702BatchExecutor.Call(channelServiceContract.getContractAddress(), BigInteger.ZERO, Numeric.hexStringToByteArray(fundData)));
                }

                BigInteger nonce = web3j.ethGetTransactionCount(
                        userEoaAddress,
                        DefaultBlockParameterName.PENDING
                ).send().getTransactionCount();

                String executePayload = batchExecutor.execute(chunkCalls, BigInteger.ZERO).encodeFunctionCall();

                RawTransaction rawTransaction;

                // 2. Only attach authorization tuple if it's the 1st chunk AND the EOA isn't delegated yet
                if (i == 0 && !isDelegated) {
                    rawTransaction = RawTransaction.createTransaction(
                            chainId.longValue(),
                            nonce,
                            maxPriorityFeePerGas,
                            maxFeePerGas,
                            gasLimit,
                            userEoaAddress,
                            BigInteger.ZERO,
                            executePayload,
                            Collections.emptyList(),
                            Collections.singletonList(generateAuthorizationTuple(chainId, batchExecutorContractAddress, nonce.add(BigInteger.ONE), credentials))
                    );
                    // Mark as delegated for subsequent chunks within the same execution
                    isDelegated = true;
                } else {
                    // Standard EIP-1559 transaction execution
                    rawTransaction = RawTransaction.createTransaction(
                            chainId.longValue(),
                            nonce,
                            gasLimit,
                            userEoaAddress,
                            BigInteger.ZERO,
                            executePayload,
                            maxPriorityFeePerGas,
                            maxFeePerGas
                    );
                }

                byte[] signedMessage = TransactionEncoder.signMessage(rawTransaction, credentials);
                web3j.ethSendRawTransaction(Numeric.toHexString(signedMessage)).send();

                try {
                    Thread.sleep(250);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Thread was interrupted while waiting for transaction mining", e);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("EIP-7702 Transaction Failed: " + e.getMessage(), e);
        }
    }

    private ArrayList<String> createVideos(String adminId) {
        var contentIds = new ArrayList<String>();
        Query query = new Query(Criteria.where("_id").is(adminId));
        Users admin = mongoDBService.findOne(query, Users.class);
        var contentTypeList = new ArrayList<String>();
        contentTypeList.add("Short Film");
        contentTypeList.add("Movie");
        contentTypeList.add("Sport");
        contentTypeList.add("Invention");
        contentTypeList.add("Innovation");

        BulkOperations contentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Content.class);
        String logoURL;
        try {
            logoURL = saveResourceImage("images/Logo.png");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        ArrayList<String> images = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            try {
                images.add(saveResourceImage("images/image" + i + ".jpg"));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        int start = findLatestContentIndex() + 1;
        mongoDBService.remove(new Query(Criteria.where("contentName").regex("^Video\\d+$")), Content.class);

        for (int i = start; i < multiplier + start; i++) {
            int random = ThreadLocalRandom.current().nextInt(0, 5);
            var contentType = contentTypeList.get(random);
            var content = mapContentRequest(contentType, admin.getUserId(),admin.getIsViolator());
            content.setYoutubeTrailerVideoID(("uuEWOAlgUVI"));
            content.setThumbnail(images.get(i % 20));
            content.setYoutubeProfilePicture(logoURL);
            content.setContentName("Video" + i);
            content.setYoutubeMainVideoID("youtubeMainVideoID" + i);
            content.setContentEnum(ContentEnum.PendingConfirmation);
            if(isAuction(content.getContentType())){
                int randomBid = ThreadLocalRandom.current().nextInt(1, 26);
                int randomCost = ThreadLocalRandom.current().nextInt(10, 50);
                content.setNumbBidders(randomBid);
                content.setStartingCost(randomCost);
                contractServiceInterface.createNewAuction(content.getContentId(), content.getNumbBidders(), content.getStartingCost(), admin.getPersonalWallet());
            }
            else {
                if (isNotYetCreatorOrPending(admin)) {
                    content.setPendingCreatorApproval(true);

                    if (isNotContentCreator(admin.getUserId())) {
                        contractServiceInterface.addContentCreator(admin.getUserId(), admin.getPersonalWallet(), admin.getRank());
                    }
                } else if (!admin.isContentCreator()) {
                    content.setPendingCreatorApproval(true);
                } else {
                    content.setContentEnum(ContentEnum.Active);
                    content.setActiveDate(Instant.now());
                }
            }
            content.setIsComplete(true);
            admin.setVideosPosted(admin.getVideosPosted() + 1);
            contentBulkOps.insert(content);
            contentIds.add(content.getContentId());
        }
        mongoDBService.save(admin);
        contentBulkOps.execute();
        return contentIds;
    }

    private boolean isNotContentCreator(String userId) {
        Query query = new Query(Criteria
                .where("_id").is(userId)
                .and("isContentCreator").is(false)
                .and("contentCreatorPending").is(false));

        Update update = new Update()
                .set("contentCreatorPending", true);

        Users updatedUser = mongoDBService.findModifyAndReturnNew(query, update, Users.class);
        return updatedUser != null;
    }

    private boolean isNotYetCreatorOrPending(Users user) {
        return !user.isContentCreator() && !user.isContentCreatorPending();
    }

    private Content mapContentRequest(String contentType, String userID, Boolean isViolator) {
        return Content.builder()
                .contentId(ObjectId.get().toHexString())
                .description("This is description")
                .numbBidders(0)
                .startingCost(0)
                .createdDate(Instant.now())
                .lastPrivacyCheck(Instant.now())
                .lastDailyCheckAt(Instant.now().minus(1, ChronoUnit.DAYS))
                .contentType(contentType)
                .releaseDate(LocalDate.now().plusDays(1))
                .creatorId(userID)
                .buyers(new ArrayList<>())
                .hype(BigDecimal.ZERO)
                .youtubeUsername("Noir")
                .isViolator(isViolator)
                .sentEmails(false)
                .contentReports(new ArrayList<>())
                .dailyCheckupStatus(BlockchainInteractionStatusEnum.Awaiting)
                .build();
    }

    private boolean isAuction(String contentType){
        return contentType.equals("Invention") || contentType.equals("Innovation");
    }

    private void approveChannels(List<String> channelIds) {
        Query query = new Query(Criteria.where("_id").in(channelIds));
        query.fields().include("_id").include("streamerInfo");

        List<Channel> channels = mongoDBService.find(query, Channel.class);
        for (Channel channel : channels) {
            approveChannelRequest(new ApproveChannelRequest(channel.getChannelId(), channel.getStreamerInfo()));
        }
    }

    private byte[] buildCall(String functionName, List parameters){
        Function function = new Function(
                functionName,
                parameters,
                Collections.emptyList()
        );
        return multiSendHelperService.buildCall(BigInteger.ZERO, function);
    }


    private ArrayList<String> createChannels(List<String> userIds, String adminId){
        int start = findLatestChannelIndex() + 1;

        if (start % multiplier == 0) {
            mongoDBService.remove(new Query(Criteria.where("channelName").regex("^Channel\\d+$")), Channel.class);
        }

        Query query = new Query(Criteria.where("_id").in(userIds));
        List<Users> users = mongoDBService.find(query, Users.class);

        Query queryAdmin = new Query(Criteria.where("_id").is(adminId));
        Users admin = mongoDBService.findOne(queryAdmin, Users.class);
        String adminJWT = jwtService.generateToken(admin);

        return generateChannelBatch(start, adminJWT, users);
    }

    private ArrayList<String> generateChannelBatch(int start, String adminJWT, List<Users> users) {
        int userCounter = 0;

        ArrayList<String> images = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            try {
                images.add(saveResourceImage("images/image" + i + ".jpg"));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        int counter = 0;
        ArrayList<String> channelIds = new ArrayList<>();
        for (int i = start; i < users.size() + start; i++) {
            int randomNumber = ThreadLocalRandom.current().nextInt(1000, 10000);
            var streamerInfo = StreamerInfo.builder()
                    .username("testname" + i)
                    .averageWeeklyViewers(randomNumber)
                    .platform("Youtube")
                    .streamerId("streamer" + i)
                    .build();
            ArrayList<StreamerInfo> streamerInfos = new ArrayList<>();
            streamerInfos.add(streamerInfo);
            ChannelRequest channelRequest = ChannelRequest.builder()
                    .channelName("Channel" + i)
                    .steamerInfo(streamerInfos)
                    .channelLogo(images.get(counter % 20))
                    .build();

            String jwt = jwtService.generateToken(users.get(userCounter));
            Channel newChannel = requestChannel(channelRequest, jwt);
            channelIds.add(newChannel.getChannelId());
            channelService.subscribeToChannel(newChannel.getChannelId(), adminJWT);
            userCounter++;
            counter++;
        }

        return channelIds;
    }

    private Channel requestChannel(ChannelRequest channelRequest, String JWT) {
        Query channelNameQuery = new Query(Criteria.where("channelName").is(channelRequest.getChannelName()));
        channelNameQuery.collation(Collation.of("en").strength(Collation.ComparisonLevel.secondary()));
        if(mongoDBService.exists(channelNameQuery, Channel.class)) {
            throw new SivantisException("Channel name " + channelRequest.getChannelName() + " already exist.");
        }

        var userId = jwtService.extractUserId(JWT);
        Query channelQuery = new Query(Criteria.where("ownerId").is(userId));
        if(mongoDBService.exists(channelQuery, Channel.class)) {
            throw new SivantisException("Sivantis is only allowing 1 channel per User");
        }

        List<Criteria> criteria = channelRequest.getSteamerInfo().stream()
                .map(streamerInfo -> {
                    return Criteria.where("streamerInfo").elemMatch(
                            Criteria.where("platform").is(streamerInfo.getPlatform())
                                    .and("streamerId").is(streamerInfo.getStreamerId())
                    );
                })
                .toList();
        Query query = new Query(new Criteria().orOperator(criteria));
        if(mongoDBService.exists(query, Channel.class)) throw new SivantisException("Another channel already uses these account(s).");

        for(StreamerInfo streamerInfo: channelRequest.getSteamerInfo()){
            if(streamerInfo.getUsername().length() > 50){
                throw new SivantisException("Invalid Username " + streamerInfo.getUsername());
            }
        }

        var newChannel = Channel.builder()
                .channelId(ObjectId.get().toHexString())
                .channelStatus(ChannelStatus.Pending)
                .channelName(channelRequest.getChannelName())
                .scheduledChannelName(null)
                .channelLogo(channelRequest.getChannelLogo())
                .ownerId(userId)
                .streamerInfo(channelRequest.getSteamerInfo())
                .awvIsUpdated(true)
                .isBanned(false)
                .nextAvailableResubmitDate(Instant.now().plus(1, ChronoUnit.DAYS))
                .nextAvailableChangeChannelNameDate(Instant.now().plus(30, ChronoUnit.DAYS))
                .createdAt(Instant.now())
                .build();

        mongoDBService.insert(newChannel);
        return newChannel;
    }

    private ArrayList<String> createUsers() {
        int latestIndex = findLatestUserIndex();

        int targetIndex = multiplier - 1;

        if (latestIndex > targetIndex) {
            // Delete all users and recreate the required amount
            mongoDBService.remove(new Query(Criteria.where("username").regex("^user\\d+$")), Users.class);
            mongoDBService.remove(new Query(), Message.class);
            mongoDBService.remove(new Query(), Payment.class);
            mongoDBService.remove(new Query(), WatchNowPayLater.class);
            mongoDBService.remove(new Query(), SivantisContractLogs.class);
            mongoDBService.remove(new Query(), Subscription.class);
            mongoDBService.remove(new Query(), PayLater.class);
            return generateUsersBatch(0);

        } else if (latestIndex < targetIndex) {
            int start = latestIndex + 1;
            return generateUsersBatch(start);

        } else {
            mongoDBService.remove(new Query(), Message.class);
            mongoDBService.remove(new Query(), Payment.class);
            mongoDBService.remove(new Query(), WatchNowPayLater.class);
            mongoDBService.remove(new Query(), SivantisContractLogs.class);
            mongoDBService.remove(new Query(), Subscription.class);
            mongoDBService.remove(new Query(), PayLater.class);
            return fetchAllUserIds();
        }
    }

    private ArrayList<String> fetchAllUserIds() {
        Query idQuery = new Query(Criteria.where("username").regex("^user\\d+$"));
        idQuery.fields().include("_id");
        List<Users> existingUsers = mongoDBService.find(idQuery, Users.class);
        return existingUsers.stream()
                .map(Users::getUserId)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private ArrayList<String> generateUsersBatch(int start) {
        BulkOperations userBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Users.class);
        ArrayList<String> userIds = new ArrayList<>();
        boolean hasOperations = false;

        for (int i = start; i < multiplier; i++) {
            var user = Users.builder()
                    .userId(ObjectId.get().toHexString())
                    .email("user" + i + "@fakemail.com")
                    .username("user" + i)
                    .googleSubject(null)
                    //UserChannelDetails
                    .personalWallet(null)
                    .isViolator(false)
                    //UserContentDetails
                    .videosPosted(0)
                    .totalHype(0.0)
                    .rank(1)
                    //UserDetails
                    .contentCreatorPending(false)
                    .password(passwordEncoder.encode("User#123"))
                    .allowedDevelopingVideos(0)
                    .role(Role.USER)
                    .enabled(true)
                    .creationDate(Instant.now())
                    .isContentCreator(false)
                    .nextWalletChangeTime(Instant.now())
                    .mfaEnabled(false)
                    .secret("")
                    .secretExpiration(Instant.now().plus(2, ChronoUnit.HOURS))
                    .deleteRequest(false)
                    .isBanned(false)
                    .broughtMasterPass(false)
                    .broughtArchonPass(false)
                    .build();

            userBulkOps.insert(user);
            userIds.add(user.getUserId());
            hasOperations = true;
        }

        if (hasOperations) {
            userBulkOps.execute();
        }
        return userIds;
    }

    private <T> int findLatestEntityIndex(Class<T> entityClass, String fieldName, String prefix) {
        Aggregation aggregation = Aggregation.newAggregation(
                // Stage 1: Match prefix + digits
                Aggregation.match(Criteria.where(fieldName).regex("^" + prefix + "\\d+$")),

                // Stage 2: Strip prefix and cast to Integer
                ctx -> new Document("$project", new Document("extractedIndex",
                        new Document("$toInt", new Document("$replaceOne", new Document("input", "$" + fieldName)
                                .append("find", prefix)
                                .append("replacement", "")))
                )),

                // Stage 3: Compute maximum value
                Aggregation.group().max("extractedIndex").as("maxIndex")
        );

        AggregationResults<Document> results = mongoDBService.aggregate(aggregation, entityClass, Document.class);
        Document result = results.getUniqueMappedResult();

        return (result != null && result.get("maxIndex") != null)
                ? result.getInteger("maxIndex")
                : -1;
    }

    // Callers:
    private int findLatestUserIndex() {
        return findLatestEntityIndex(Users.class, "username", "user");
    }

    private int findLatestChannelIndex() {
        return findLatestEntityIndex(Channel.class, "channelName", "Channel");
    }

    private int findLatestContentIndex() {
        return findLatestEntityIndex(Content.class, "contentName", "Video");
    }

    private String createAdminAccount() {
        String adminEmail = "admin@fakemail.com";

        // 1. Check if the admin account already exists
        Query query = new Query(Criteria.where("email").is(adminEmail));
        Optional<Users> existingAdmin = mongoDBService.findOptional(query, Users.class);
        if (existingAdmin.isPresent()) {
            return existingAdmin.get().getUserId();
        }

        // 2. If no admin exists, construct and save a new one
        Users user = Users.builder()
                .userId(ObjectId.get().toHexString())
                .email(adminEmail)
                .username("admin")
                .googleSubject(null)
                // UserChannelDetails
                .personalWallet(credentialsService.getCredentials().getAddress())
                .isViolator(false)
                // UserContentDetails
                .videosPosted(0)
                .totalHype(0.0)
                .rank(1)
                // UserDetails
                .contentCreatorPending(false)
                .password(passwordEncoder.encode("Admin#123"))
                .allowedDevelopingVideos(0)
                .role(Role.ADMIN)
                .enabled(true)
                .creationDate(Instant.now())
                .isContentCreator(false)
                .nextWalletChangeTime(Instant.now())
                .mfaEnabled(false)
                .secret("")
                .secretExpiration(Instant.now().plus(2, ChronoUnit.HOURS))
                .deleteRequest(false)
                .broughtMasterPass(false)
                .broughtArchonPass(false)
                .isBanned(false)
                .build();

        mongoDBService.insert(user);
        return user.getUserId();
    }

    private void approveChannelRequest(ApproveChannelRequest approveChannelRequest) {
        Query query = new Query(Criteria.where("_id").is(approveChannelRequest.getChannelId()));
        query.fields().include("_id").include("channelName").include("ownerId");
        Channel channel = mongoDBService.findOptional(query, Channel.class).orElseThrow(
                () -> new SivantisException("No channel with this id found.")
        );
        var highestAverageWeeklyViewers = channelService.getHighestAWV(approveChannelRequest.getStreamerInfo().stream().map(StreamerInfo::getAverageWeeklyViewers).toList());
        contractServiceInterface.createChannel(
                channel.getChannelId(),
                channel.getChannelName(),
                highestAverageWeeklyViewers,
                channel.getOwnerId()
        );
        Update update = new Update().set("streamerInfo", approveChannelRequest.getStreamerInfo());
        mongoDBService.updateFirst(query, update, Channel.class);
    }

    private String saveResourceImage(String resourcePath) throws IOException {
        String s3Key = "youtube-images/" + resourcePath;

        if (doesObjectExist(s3Key)) {
            return buildPublicUrl(s3Key);
        }

        ClassPathResource resource = new ClassPathResource(resourcePath);
        if (!resource.exists()) {
            throw new IllegalArgumentException("Resource not found in classpath: " + resourcePath);
        }

        String contentType = MediaTypeFactory.getMediaType(resource)
                .map(MediaType::toString)
                .orElse("image/jpeg");

        long contentLength = resource.contentLength();

        try (InputStream inputStream = resource.getInputStream()) {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .contentType(contentType)
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromInputStream(inputStream, contentLength));

            return buildPublicUrl(s3Key);
        }
    }

    private boolean doesObjectExist(String s3Key) {
        try {
            HeadObjectRequest headObjectRequest = HeadObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();

            s3Client.headObject(headObjectRequest);
            return true;
        } catch (NoSuchKeyException e) {
            return false;
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return false;
            }
            throw e;
        }
    }

    private String buildPublicUrl(String key) {
        String endpoint = s3Endpoint;
        if (endpoint != null && !endpoint.isBlank()) {
            // Dev (MinIO): http://localhost:9000/dev-youtube-images/youtube-images/uuid.jpg
            return String.format("%s/%s/%s", endpoint, bucketName, key);
        } else {
            // Prod (AWS S3): https://prod-youtube-images.s3.us-east-1.amazonaws.com/youtube-images/uuid.jpg
            return String.format("https://%s.s3.%s.amazonaws.com/%s",
                    bucketName,
                    Region.US_EAST_1,
                    key);
        }
    }

    private String getExtensionFromContentType(String contentType) {
        if (contentType.contains("png")) return ".png";
        if (contentType.contains("webp")) return ".webp";
        if (contentType.contains("gif")) return ".gif";
        return ".jpg";
    }

    private AuthorizationTuple generateAuthorizationTuple(BigInteger chainId, String delegateAddress, BigInteger nonce, Credentials credentials) {
        // 1. RLP Encode the tuple elements: [chainId, address, nonce]
        List<RlpType> rlpList = new ArrayList<>();
        rlpList.add(RlpString.create(chainId));
        rlpList.add(RlpString.create(Numeric.hexStringToByteArray(delegateAddress)));
        rlpList.add(RlpString.create(nonce));

        byte[] rlpEncoded = RlpEncoder.encode(new RlpList(rlpList));

        // 2. Prepend EIP-7702 Magic Byte (0x05)
        byte[] magic = new byte[]{0x05};
        byte[] payloadToSign = new byte[magic.length + rlpEncoded.length];
        System.arraycopy(magic, 0, payloadToSign, 0, magic.length);
        System.arraycopy(rlpEncoded, 0, payloadToSign, magic.length, rlpEncoded.length);

        // 3. Hash and Sign (yParity extraction replaces standard v formatting)
        byte[] hashedPayload = Hash.sha3(payloadToSign);
        Sign.SignatureData signature = Sign.signMessage(hashedPayload, credentials.getEcKeyPair(), false);

        // 4. EIP-7702 expects yParity (0 or 1), not standard v (27 or 28)
        byte vByte = signature.getV()[0];
        int yParity = (vByte >= 27) ? vByte - 27 : vByte;

        return new AuthorizationTuple(
                chainId,
                delegateAddress,
                nonce,
                BigInteger.valueOf(yParity),
                new BigInteger(1, signature.getR()),
                new BigInteger(1, signature.getS())
        );
    }


}
