package com.athena.Services;

import com.athena.DTO.*;
import com.athena.Exception.SivantisException;
import com.athena.Modal.Blockchain.ContractFunctionDetails;
import com.athena.Modal.Blockchain.ContractFunctionEnum;
import com.athena.Modal.Channel.Channel;
import com.athena.Modal.Channel.ChannelStatus;
import com.athena.Modal.Channel.StreamerInfo;
import com.athena.Modal.Channel.Subscription;
import com.athena.Modal.Content.Buyer;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Content.ContentEnum;
import com.athena.Modal.Job.JobType;
import com.athena.Modal.Job.Jobs;
import com.athena.Modal.Message.Message;
import com.athena.Modal.PayLater;
import com.athena.Modal.Payment.Payment;
import com.athena.Modal.Payment.PaymentEnum;
import com.athena.Modal.Payment.PurchaseType;
import com.athena.Modal.Transactions.PayForContentTransaction;
import com.athena.Modal.Transactions.WatchNowPayLaterTransaction;
import com.athena.Modal.WatchNowPayLater.WatchNowPayLater;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import org.springframework.dao.DuplicateKeyException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.MongoExpression;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.aggregation.AddFieldsOperation;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Collation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.lookup;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.unwind;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChannelService {
    private final JwtService jwtService;
    private final PaymentService paymentService;
    private final MongoDBService mongoDBService;
    private final MessageService messageService;
    private final S3StorageService s3StorageService;
    private final ManaPriceService manaPriceService;
    private final ContractServiceInterface contractServiceInterface;
    private final ClientSideMultiSendContractService clientSideMultiSendContractService;

    private final Integer minRequiredAWV = 1000;
    private final Integer maxNumberOfBuyers = 50;

    @Value("${kick.clientId:}")
    private String clientId;
    @Value("${kick.client.secret:}")
    private String clientSecret;
    @Value("${url}")
    private String frontendURL;

    @Scheduled(cron = "0 0 20 ? * SUN", zone = "America/New_York")
    @SchedulerLock(name = "averageWeeklyViewersUpdate", lockAtMostFor = "PT2M", lockAtLeastFor = "PT30S")
    public void averageWeeklyViewersUpdate() {
        try {
            mongoDBService.insert(
                    Jobs.builder()
                            .jobType(JobType.AverageWeeklyViewersUpdate)
                            .build()
            );
        } catch (DuplicateKeyException ignored) {}
    }

    @Scheduled(cron = "0 0 5,11,17,23 * * *", zone = "America/New_York")
    @SchedulerLock(name = "watchNowPayLaterPayments", lockAtMostFor = "PT2M", lockAtLeastFor = "PT30S")
    public void watchNowPayLaterPayments() {
        try {
            mongoDBService.insert(
                    Jobs.builder()
                            .jobType(JobType.WatchNowPayLaterPayment)
                            .build()
            );
        } catch (DuplicateKeyException ignored) {}
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "America/New_York")
    @SchedulerLock(name = "checkBannedChannels", lockAtMostFor = "PT1M", lockAtLeastFor = "PT30S")
    public void checkBannedChannels(){
        LocalDate currentDate = LocalDate.now();
        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("isBanned").is(true),
                        Criteria.where("unbanDate").is(currentDate)
                )
        );
        Update update = new Update().set("isBanned", false);
        mongoDBService.updateMulti(query, update, Channel.class);
    }

    public ResponseEntity<String> exchangeCodeForToken(KickTokenRequest kickTokenRequest) {
        if(clientId.isEmpty()){
            System.out.println("Set kick.clientId in application-dev.properties file to exchange kick code");
            return null;
        }
        if(clientSecret.isEmpty()){
            System.out.println("Set kick.client.secret in application-dev.properties file to exchange kick code");
            return null;
        }

        String tokenUrl = "https://id.kick.com/oauth/token";

        String fullUrl = kickTokenRequest.getRedirectUri();
        URI uri = URI.create(fullUrl);
        String path = uri.getPath();
        if (path.startsWith("/Channel")) {
            kickTokenRequest.setRedirectUri(frontendURL + "/Add/Channel/Kick");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        String body = UriComponentsBuilder.newInstance()
                .queryParam("grant_type", "authorization_code")
                .queryParam("client_id", clientId)
                .queryParam("client_secret", clientSecret)
                .queryParam("redirect_uri", kickTokenRequest.getRedirectUri())
                .queryParam("code_verifier", kickTokenRequest.getCodeVerifier())
                .queryParam("code", kickTokenRequest.getCode())
                .build()
                .toUri()
                .getRawQuery(); // Gets query string format

        HttpEntity<String> httpEntity = new HttpEntity<>(body, headers);


        try {
            ResponseEntity<String> response = RestClient.create()
                    .post()
                    .uri(tokenUrl)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(httpEntity)
                    .retrieve()
                    .toEntity(String.class);
            return ResponseEntity.ok(response.getBody());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Token exchange failed: " + e.getMessage());
        }
    }

    public Channel editChannel(EditChannelRequest editChannelRequest, String JWT) {
        Query query = new Query(Criteria.where("_id").is(editChannelRequest.getChannelID()));
        var channel = mongoDBService.findOptional(query, Channel.class)
                .orElseThrow(() -> new SivantisException("Channel not found"));

        if (!channel.getOwnerId().equals(jwtService.extractUserId(JWT))) {
            throw new SivantisException("You are not the owner of this channel");
        }
        if (editChannelRequest.getChannelDescription().length() > 1000) {
            throw new SivantisException("Description is too large");
        }

        // 1. Track what has changed
        boolean descriptionChanged = !Objects.equals(channel.getChannelDescription(), editChannelRequest.getChannelDescription());

        // 2. Evaluate Banner changes
        String bannerUrl = channel.getChannelBanner();
        String newBanner = editChannelRequest.getChannelBanner();
        boolean bannerChanged = false;

        if (newBanner != null && !newBanner.trim().isEmpty()) {
            if (newBanner.startsWith("data:image/")) {
                bannerChanged = true;
            }
        }

        // 3. Evaluate Logo changes
        String logoUrl = channel.getChannelLogo();
        String newLogo = editChannelRequest.getChannelLogo();
        boolean logoChanged = false;

        if (newLogo != null && !newLogo.trim().isEmpty()) {
            if (newLogo.startsWith("data:image/")) {
                logoChanged = true;
            }
        }

        // 4. Validate & Evaluate Streamer Links changes
        List<EditChannelRequest.StreamerLinks> requestLinks = editChannelRequest.getStreamerLinks();
        if (requestLinks.size() != channel.getStreamerInfo().size()) {
            throw new SivantisException("Invalid number of StreamerLinks");
        }

        boolean linksChanged = false;
        for (int index = 0; index < requestLinks.size(); index++) {
            EditChannelRequest.StreamerLinks link = requestLinks.get(index);
            if ("Youtube".equals(link.getPlatform())) {
                var existingInfo = channel.getStreamerInfo().get(index);
                if (!Objects.equals(existingInfo.getYoutubeChannelId(), link.getYoutubeChannelId())) {
                    linksChanged = true;
                    break;
                }
            }
        }

        // --- EARLY EXIT IF NO CHANGES DETECTED ---
        if (!descriptionChanged && !bannerChanged && !logoChanged && !linksChanged) {
            return channel; // Bypasses S3 and MongoDB writes entirely!
        }

        // 5. Perform S3 operations ONLY if base64 images actually need uploading
        if (newBanner != null && newBanner.startsWith("data:image/")) {
            validateImagePayload(newBanner, 6 * 1024 * 1024, "Selected banner file is larger than 6MB");
            bannerUrl = s3StorageService.uploadBase64Image(newBanner, "banners");
            if (channel.getChannelBanner() != null && !channel.getChannelBanner().trim().isEmpty()) {
                s3StorageService.deleteFileByUrl(channel.getChannelBanner());
            }
        }

        if (newLogo != null && newLogo.startsWith("data:image/")) {
            validateImagePayload(newLogo, 4 * 1024 * 1024, "Selected logo file is larger than 4MB");
            logoUrl = s3StorageService.uploadBase64Image(newLogo, "logos");
            if (channel.getChannelLogo() != null && !channel.getChannelLogo().trim().isEmpty()) {
                s3StorageService.deleteFileByUrl(channel.getChannelLogo());
            }
        }

        Update update = new Update()
                .set("channelLogo", logoUrl)
                .set("channelBanner", bannerUrl)
                .set("channelDescription", editChannelRequest.getChannelDescription());

        for (int index = 0; index < requestLinks.size(); index++) {
            EditChannelRequest.StreamerLinks link = requestLinks.get(index);
            if ("Youtube".equals(link.getPlatform())) {
                update.set("streamerInfo." + index + ".youtubeChannelId", link.getYoutubeChannelId());
            }
        }

        return mongoDBService.findModifyAndReturnNew(query, update, Channel.class);
    }

    private void validateImagePayload(String dataUrl, long maxSizeBytes, String errorMessage) {
        if (!dataUrl.contains(",")) {
            throw new SivantisException("Invalid image format");
        }

        String base64Data = dataUrl.split(",")[1];
        byte[] decodedBytes = Base64.getDecoder().decode(base64Data);

        if (decodedBytes.length > maxSizeBytes) {
            throw new SivantisException(errorMessage);
        }
    }

    public Map<String, Integer> getUpcomingChannelPurchases(List<String> channelIds) {
        LocalDate today = LocalDate.now();
        LocalDate threeDaysFromNow = today.plusDays(3);

        AddFieldsOperation convertContentIdStage = AddFieldsOperation.builder()
                .addField("contentObjectId")
                .withValue(MongoExpression.create("{$toObjectId: '$contentId'}"))
                .build();

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("buyerId").in(channelIds)),
                convertContentIdStage,
                lookup("content", "contentObjectId", "_id", "contentDetails"),
                unwind("$contentDetails"),

                Aggregation.match(
                        Criteria.where("contentDetails.releaseDate")
                                .gte(today)
                                .lte(threeDaysFromNow)
                ),

                Aggregation.group("buyerId")
                        .addToSet("contentId").as("uniqueContents"),

                Aggregation.project()
                        .and("_id").as("channelId")
                        .and("uniqueContents").size().as("count")
        );


        AggregationResults<UpcomingChannelPurchases> results = mongoDBService.aggregate(
                aggregation, Payment.class, UpcomingChannelPurchases.class
        );

        return results.getMappedResults().stream()
                .collect(Collectors.toMap(
                        UpcomingChannelPurchases::channelId,
                        UpcomingChannelPurchases::count
                ));
    }

    public Double payForContent(ChannelPaymentRequest channelPaymentRequest, String JWT) {
        Query query = new Query(Criteria.where("_id").is(channelPaymentRequest.getChannelId()));
        Channel channel = mongoDBService.findOptional(query, Channel.class).orElseThrow(
                () -> new SivantisException("Channel Not Found")
        );
        if(channel.getIsBanned()){
            throw new SivantisException("This channel is currently banned from buying Content");
        }
        if(!channel.getOwnerId().equals(jwtService.extractUserId(JWT))){
            throw new SivantisException("You are not the owner of this channel");
        }
        if(!channel.getChannelStatus().equals(ChannelStatus.Approved)){
            throw new SivantisException("Channel Status Not Approved");
        }
        var highestAverageWeeklyViewers = getHighestAWV(channel.getStreamerInfo().stream().map(StreamerInfo::getAverageWeeklyViewers).collect(Collectors.toList()));
        var threshold = (minRequiredAWV * .9);
        if(highestAverageWeeklyViewers < (threshold)){
            throw new SivantisException("This channel is below the minimum required Average weekly viewer threshold of " + threshold);
        }
        Query contentQuery = new Query(Criteria.where("_id").is(channelPaymentRequest.getContentId()));
        contentQuery.fields().include("_id").include("contentEnum").include("buyers")
                .include("contentType").include("creatorId");
        var content = mongoDBService.findOptional(contentQuery, Content.class).orElseThrow(
                () -> new SivantisException("Content not found")
        );
        if(content.getBuyers().size() == maxNumberOfBuyers){
            throw new SivantisException("This video has exceed it's maximum number of Buyers of: " + maxNumberOfBuyers);
        }
        if(!content.getContentEnum().equals(ContentEnum.Active)){
            throw new SivantisException("This video is no longer active");
        }
        var manaPrice = manaPriceService.latestValue;
        if(!clientSideMultiSendContractService.hasSufficientChannelBalance(channel.getChannelId(), manaPrice, highestAverageWeeklyViewers, content.getContentType(), 1, pendingChannelPurchasesManaAmount(channel.getChannelId()))){
            throw new SivantisException("Insufficient Channel Balance");
        }

        Query paymentQuery = new Query(Criteria.where("buyerId").is(channelPaymentRequest.getChannelId())
                .and("contentId").is(channelPaymentRequest.getContentId()));
        paymentQuery.fields().include("_id").include("status");
        mongoDBService.findOptional(paymentQuery, Payment.class).ifPresentOrElse(
                payment -> {
                    if(payment.getStatus().equals(PaymentEnum.Purchased)){
                        throw new SivantisException("Content Already Purchased");
                    }
                    if(payment.getStatus().equals(PaymentEnum.PendingRefund)){
                        throw new SivantisException("Refund is Currently Pending");
                    }
                    if (!tryMarkingPaymentAsPendingPurchase(
                            payment.getPaymentId(),
                            channelPaymentRequest.getChannelId(),
                            channel.getOwnerId(),
                            channelPaymentRequest.getContentId(),
                            highestAverageWeeklyViewers,
                            content.getContentType(),
                            PurchaseType.Purchase)
                    ) {
                        throw new SivantisException("Purchase already processed or is pending");
                    }


                },
                () -> {
                    if (!tryMarkingPaymentAsPendingPurchase(
                            channelPaymentRequest.getChannelId(),
                            channel.getOwnerId(),
                            channelPaymentRequest.getContentId(),
                            highestAverageWeeklyViewers,
                            content.getContentType(),
                            PurchaseType.Purchase)
                    ) {
                        throw new SivantisException("Purchase already processed or is pending");
                    }
                }
        );

        this.contractServiceInterface.payForContent(
                channel.getChannelId(),
                content.getContentId(),
                content.getCreatorId(),
                content.getContentType(),
                channel.getOwnerId(),
                manaPrice,
                highestAverageWeeklyViewers
        );
        return manaAmountSpent(manaPrice, highestAverageWeeklyViewers, content.getContentType());
    }

    public Double watchNowPayLater(WatchNowPayLaterRequest watchNowPayLaterRequest, String JWT) {
        if(watchNowPayLaterRequest.paymentIncrements() < 1 || watchNowPayLaterRequest.paymentIncrements() > 8) {
            throw new SivantisException("Payment Increments entered is currently not Available");
        }
        Query query = new Query(Criteria.where("_id").is(watchNowPayLaterRequest.channelId()));
        Channel channel = mongoDBService.findOptional(query, Channel.class).orElseThrow(
                () -> new SivantisException("Channel Not Found")
        );
        if(channel.getIsBanned()){
            throw new SivantisException("This channel is currently banned from buying Content");
        }
        if(!channel.getOwnerId().equals(jwtService.extractUserId(JWT))){
            throw new SivantisException("You are not the owner of this channel");
        }
        if(!channel.getChannelStatus().equals(ChannelStatus.Approved)){
            throw new SivantisException("Channel Status Not Approved");
        }

        var highestAverageWeeklyViewers = getHighestAWV(channel.getStreamerInfo().stream().map(StreamerInfo::getAverageWeeklyViewers).collect(Collectors.toList()));
        var threshold = (minRequiredAWV * .9);
        if(highestAverageWeeklyViewers < (threshold)){
            throw new SivantisException("This channel is below the minimum required Average weekly viewer threshold of " + threshold);
        }
        Query contentQuery = new Query(Criteria.where("_id").is(watchNowPayLaterRequest.contentId()));
        contentQuery.fields().include("_id").include("contentEnum").include("buyers")
                .include("contentType").include("creatorId");
        var content = mongoDBService.findOptional(contentQuery, Content.class).orElseThrow(
                () -> new SivantisException("Content not found")
        );
        if(content.getBuyers().size() == maxNumberOfBuyers){
            throw new SivantisException("This video has exceed it's maximum number of Buyers of: " + maxNumberOfBuyers);
        }
        if(!content.getContentEnum().equals(ContentEnum.Active)){
            throw new SivantisException("This video is no longer active");
        }
        var manaPrice = manaPriceService.latestValue;
        if(!clientSideMultiSendContractService.hasSufficientChannelBalance(channel.getChannelId(), manaPrice, highestAverageWeeklyViewers, content.getContentType(), watchNowPayLaterRequest.paymentIncrements(), pendingChannelPurchasesManaAmount(channel.getChannelId()))){
            throw new SivantisException("Insufficient Channel Balance");
        }
        Query paymentQuery = new Query(Criteria.where("buyerId").is(watchNowPayLaterRequest.channelId())
                .and("contentId").is(watchNowPayLaterRequest.contentId()));
        paymentQuery.fields().include("_id").include("status");
        mongoDBService.findOptional(paymentQuery, Payment.class).ifPresentOrElse(
                payment -> {
                    if(payment.getStatus().equals(PaymentEnum.Purchased)){
                        throw new SivantisException("Content Already Purchased");
                    }
                    if(payment.getStatus().equals(PaymentEnum.PendingRefund)){
                        throw new SivantisException("Refund is Currently Pending");
                    }
                    if (!tryMarkingPaymentAsPendingPurchase(
                            payment.getPaymentId(),
                            watchNowPayLaterRequest.channelId(),
                            channel.getOwnerId(),
                            watchNowPayLaterRequest.contentId(),
                            highestAverageWeeklyViewers,
                            content.getContentType(),
                            PurchaseType.WNPL)
                    ) {
                        throw new SivantisException("Purchase already processed or is pending");
                    }
                },
                () -> {
                    if (!tryMarkingPaymentAsPendingPurchase(
                            watchNowPayLaterRequest.channelId(),
                            channel.getOwnerId(),
                            watchNowPayLaterRequest.contentId(),
                            highestAverageWeeklyViewers,
                            content.getContentType(),
                            PurchaseType.WNPL)
                    ) {
                        throw new SivantisException("Purchase already processed or is pending");
                    }
                }
        );
        this.contractServiceInterface.watchNowPayLater(
                channel.getChannelId(),
                content.getContentId(),
                content.getCreatorId(),
                content.getContentType(),
                channel.getOwnerId(),
                watchNowPayLaterRequest.paymentIncrements(),
                manaPrice,
                highestAverageWeeklyViewers
        );
        return manaAmountSpent(manaPrice, highestAverageWeeklyViewers, content.getContentType());
    }

    public HashMap<String, String> batchPurchase(ArrayList<String> contentIds, String jwt) {
        HashMap<String, String> result = new HashMap<>();
        String userId = jwtService.extractUserId(jwt);
        Query query = new Query(Criteria.where("ownerId").is(userId));
        Channel channel = mongoDBService.findOptional(query, Channel.class).orElseThrow(
                () -> new SivantisException("Channel Not Found")
        );
        if(channel.getIsBanned()){
            throw new SivantisException("This channel is currently banned from buying Content");
        }
        if(!channel.getChannelStatus().equals(ChannelStatus.Approved)){
            throw new SivantisException("Channel Status Not Approved");
        }
        var highestAverageWeeklyViewers = getHighestAWV(channel.getStreamerInfo().stream().map(StreamerInfo::getAverageWeeklyViewers).collect(Collectors.toList()));
        var threshold = (minRequiredAWV * .9);
        if(highestAverageWeeklyViewers < (threshold)){
            throw new SivantisException("This channel is below the minimum required Average weekly viewer threshold of " + threshold);
        }
        double channelBalance = clientSideMultiSendContractService.channelBalance(channel.getChannelId(), pendingChannelPurchasesManaAmount(channel.getChannelId()));

        Query existingPaymentsQuery = Query.query(
                Criteria.where("buyerId").is(channel.getChannelId())
                        .and("contentId").in(contentIds)
        );
        existingPaymentsQuery.fields().include("_id").include("status").include("contentId");

        List<Payment> existingPayments = mongoDBService.find(existingPaymentsQuery, Payment.class);
        Map<String, Payment> paymentByContentId = existingPayments.stream()
                .collect(Collectors.toMap(Payment::getContentId, p -> p));

        List<String> contentIdsToInsert = new ArrayList<>();
        List<Payment> paymentsToUpdateToPending = new ArrayList<>();

        for (String contentId : contentIds) {
            Payment payment = paymentByContentId.get(contentId);

            if (payment == null) {
                contentIdsToInsert.add(contentId);
            } else {
                switch (payment.getStatus()) {
                    case Purchased:
                        result.put(contentId, "FAILED: Content Already Purchased");
                        break;
                    case PendingRefund:
                        result.put(contentId, "FAILED: Refund is Currently Pending");
                        break;
                    case RefundedPurchase:
                        paymentsToUpdateToPending.add(payment);
                        break;
                    default:
                        result.put(contentId, "FAILED: Purchase already processed or is pending");
                        break;
                }
            }
        }

        Set<String> cartDeletionIds = new HashSet<>();
        int paymentIncrements = 4;

        if (!paymentsToUpdateToPending.isEmpty()) {
            List<String> contentIdsToGet = new ArrayList<>();
            for (Payment payment : paymentsToUpdateToPending) {
                contentIdsToGet.add(payment.getContentId());
            }

            BulkOperations paymentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Payment.class);
            BulkOperations contentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Content.class);
            Query contentIdsQuery = Query.query(Criteria.where("_id").in(contentIdsToGet));
            List<Content> contentList = mongoDBService.find(contentIdsQuery, Content.class);
            ArrayList<WatchNowPayLaterRecord> watchNowPayLaterRecords = new ArrayList<>();
            List<PendingPaymentRecord> pendingPaymentRecords = new ArrayList<>();
            for (Content content : contentList) {
                if(content.getBuyers().size() == maxNumberOfBuyers){
                    result.put(content.getContentId(), "FAILED: This video has exceed it's maximum number of Buyers of: " + maxNumberOfBuyers);
                    continue;
                }
                if(!content.getContentEnum().equals(ContentEnum.Active)){
                    result.put(content.getContentId(), "FAILED: This video is no longer active");
                    continue;
                }

                double manaPrice = manaPriceService.latestValue;
                BigDecimal dollarAmount = BigDecimal.valueOf(
                        contractServiceInterface.priceOfContent(content.getContentType()) * highestAverageWeeklyViewers
                );
                BigDecimal totalManaSpent = dollarAmount.divide(BigDecimal.valueOf(manaPrice), RoundingMode.HALF_UP);
                double manaSpentIncrement = totalManaSpent.doubleValue() / paymentIncrements;
                if(channelBalance - manaSpentIncrement  <= 0) {
                    result.put(content.getContentId(), "FAILED: Insufficient Balance");
                    continue;
                }
                cartDeletionIds.add(content.getContentId());
                watchNowPayLaterRecords.add(new WatchNowPayLaterRecord(
                        content.getContentId(),
                        content.getCreatorId(),
                        content.getContentType()
                ));

                channelBalance = channelBalance - manaSpentIncrement;
                Payment payment = paymentByContentId.get(content.getContentId());

                Query paymentBulkOpsQuery = Query.query(Criteria.where("_id").is(payment.getPaymentId()));
                Update paymentBulkOpsUpdate = new Update()
                        .set("status", PaymentEnum.PendingPurchase.name())
                        .set("manaToCreator", totalManaSpent.multiply(new BigDecimal("0.9")))
                        .set("paymentDate", Instant.now())
                        .set("manaAmount", totalManaSpent)
                        .set("dollarAmount", dollarAmount)
                        .set("purchaseType", PurchaseType.WNPL.name());
                paymentBulkOps.updateOne(paymentBulkOpsQuery, paymentBulkOpsUpdate);

                Buyer newBuyer = new Buyer(channel.getChannelId(), payment.getManaAmount());
                Query contentBulkQuery = new Query(Criteria.where("_id").is(content.getContentId()));

                Update contentUpdate = new Update().push("buyers").sort(Sort.by(Sort.Direction.DESC, "manaAmount")).each(newBuyer)
                        .inc("hype", payment.getDollarAmount().multiply(BigDecimal.valueOf(paymentService.buyModifier)));

                contentBulkOps.updateOne(contentBulkQuery, contentUpdate);
                pendingPaymentRecords.add(new PendingPaymentRecord(payment, content.getContentId()));
            }

            paymentBulkOps.execute();

            this.contractServiceInterface.watchNowPayLaterBulk(
                    channel.getChannelId(),
                    watchNowPayLaterRecords,
                    channel.getOwnerId(),
                    paymentIncrements,
                    manaPriceService.latestValue,
                    highestAverageWeeklyViewers
            );

            contentBulkOps.execute();
            messageService.pendingPaymentBulkChannelMessage(channel.getChannelId(), channel.getOwnerId(), pendingPaymentRecords);
        }

        if (!contentIdsToInsert.isEmpty()) {
            Query contentQuery = Query.query(Criteria.where("_id").in(contentIdsToInsert));
            List<Content> contents = mongoDBService.find(contentQuery, Content.class);
            Map<String, Content> contentMap = contents.stream()
                    .collect(Collectors.toMap(Content::getContentId, c -> c));

            List<Payment> newPaymentsToInsert = new ArrayList<>();

            for (String contentId : contentIdsToInsert) {
                Double manaPrice = manaPriceService.latestValue;
                Content content = contentMap.get(contentId);
                if (content == null) {
                    result.put(contentId, "FAILED: Content not found");
                    continue;
                }
                if(content.getBuyers().size() == maxNumberOfBuyers){
                    result.put(content.getContentId(), "FAILED: This video has exceed it's maximum number of Buyers of: " + maxNumberOfBuyers);
                    continue;
                }
                if(!content.getContentEnum().equals(ContentEnum.Active)){
                    result.put(content.getContentId(), "FAILED: This video is no longer active");
                    continue;
                }

                BigDecimal dollarAmount = BigDecimal.valueOf(
                        contractServiceInterface.priceOfContent(content.getContentType()) * highestAverageWeeklyViewers
                );
                BigDecimal manaAmount = dollarAmount.divide(BigDecimal.valueOf(manaPrice), RoundingMode.HALF_UP);
                double manaSpentIncrement = manaAmount.doubleValue() / paymentIncrements;

                if(channelBalance - manaSpentIncrement < 0) {
                    result.put(content.getContentId(), "FAILED: Insufficient Balance");
                    continue;
                }

                channelBalance = channelBalance - manaSpentIncrement;

                Payment newPayment = Payment.builder()
                        .paymentId(ObjectId.get().toHexString())
                        .contentId(contentId)
                        .buyerId(channel.getChannelId())
                        .manaAmount(manaAmount)
                        .dollarAmount(dollarAmount)
                        .refundDate(null)
                        .paymentDate(Instant.now())
                        .manaToCreator(manaAmount.multiply(new BigDecimal("0.9")))
                        .status(PaymentEnum.PendingPurchase)
                        .purchaseType(PurchaseType.WNPL)
                        .transactionHash(null)
                        .build();

                newPaymentsToInsert.add(newPayment);
            }

            if (!newPaymentsToInsert.isEmpty()) {
                BulkOperations contentBulkOps = mongoDBService.bulkOps(BulkOperations.BulkMode.UNORDERED, Content.class);
                List<PendingPaymentRecord> pendingPaymentRecords = new ArrayList<>();
                try {
                    mongoDBService.insertAll(newPaymentsToInsert);
                    ArrayList<WatchNowPayLaterRecord> watchNowPayLaterRecords = new ArrayList<>();
                    for (Payment payment : newPaymentsToInsert) {
                        Content content = contentMap.get(payment.getContentId());
                        cartDeletionIds.add(content.getContentId());
                        watchNowPayLaterRecords.add(new WatchNowPayLaterRecord(
                                content.getContentId(),
                                content.getCreatorId(),
                                content.getContentType()
                        ));

                        Buyer newBuyer = new Buyer(channel.getChannelId(), payment.getManaAmount());
                        Query contentBulkQuery = new Query(Criteria.where("_id").is(content.getContentId()));

                        Update contentUpdate = new Update().push("buyers").sort(Sort.by(Sort.Direction.DESC, "manaAmount")).each(newBuyer)
                                .inc("hype", payment.getDollarAmount().multiply(BigDecimal.valueOf(paymentService.buyModifier)));

                        contentBulkOps.updateOne(contentBulkQuery, contentUpdate);
                        pendingPaymentRecords.add(new PendingPaymentRecord(payment, content.getContentId()));
                    }

                    this.contractServiceInterface.watchNowPayLaterBulk(
                            channel.getChannelId(),
                            watchNowPayLaterRecords,
                            channel.getOwnerId(),
                            paymentIncrements,
                            manaPriceService.latestValue,
                            highestAverageWeeklyViewers
                    );

                    contentBulkOps.execute();
                    messageService.pendingPaymentBulkChannelMessage(channel.getChannelId(), channel.getOwnerId(), pendingPaymentRecords);
                } catch (DuplicateKeyException e) {
                    for (Payment payment : newPaymentsToInsert) {
                        result.putIfAbsent(payment.getContentId(), "FAILED: Concurrent Purchase Detected");
                    }
                }
            }
        }
        Query cartQuery = Query.query(Criteria.where("contentId").in(cartDeletionIds).and("userId").is(userId));
        mongoDBService.remove(cartQuery, PayLater.class);
        return result;
    }

    public void refundPayment(ChannelPaymentRequest channelRefundPaymentRequest, String JWT) {
        Query query = new Query(Criteria.where("_id").is(channelRefundPaymentRequest.getChannelId()));
        var channel = mongoDBService.findOptional(query, Channel.class).orElseThrow(
                () -> new SivantisException("Channel Not Found")
        );
        if(!channel.getOwnerId().equals(jwtService.extractUserId(JWT))){
            throw new SivantisException("You are not the owner of this channel");
        }
        Query contentQuery = new Query(Criteria.where("_id").is(channelRefundPaymentRequest.getContentId()));
        contentQuery.fields().include("_id").include("contentEnum");
        var content = mongoDBService.findOptional(contentQuery, Content.class).orElseThrow(
                () -> new SivantisException("Content not found")
        );
        if(!content.getContentEnum().equals(ContentEnum.Active)){
            throw new SivantisException("This video is no longer active");
        }
        Query paymentQuery = new Query(Criteria.where("buyerId").is(channelRefundPaymentRequest.getChannelId())
                .and("contentId").is(channelRefundPaymentRequest.getContentId()));
        paymentQuery.fields().include("_id").include("status");
        Payment payment = mongoDBService.findOptional(paymentQuery, Payment.class).orElseThrow(
                () -> new SivantisException("Payment not found")
        );
        if(payment.getStatus().equals(PaymentEnum.RefundedPurchase)){
            throw new SivantisException("This video was already refunded");
        }
        if(payment.getStatus().equals(PaymentEnum.PendingPurchase)){
            boolean cancelled = cancelPayment(payment, channel.getOwnerId());
            if(cancelled) return;
        }
        if (!tryMarkingPaymentAsPendingRefund(payment.getPaymentId())) {
            throw new SivantisException("Refund already processed or is pending");
        }
        BigDecimal manaAmount = payment.getManaAmount();
        Query watchNowPayLaterQuery = Query.query(Criteria.where("channelId").is(channelRefundPaymentRequest.getChannelId())
                .and("contentId").is(channelRefundPaymentRequest.getContentId()));
        if  (mongoDBService.exists(watchNowPayLaterQuery, WatchNowPayLater.class)){
            contractServiceInterface.refundWatchNowPayLaterPayment(
                    content.getCreatorId(),
                    content.getContentId(),
                    channel.getChannelId(),
                    channel.getOwnerId(),
                    manaAmount
            );
            mongoDBService.remove(watchNowPayLaterQuery, WatchNowPayLater.class);
        } else {
            contractServiceInterface.refundPayment(
                    content.getCreatorId(),
                    content.getContentId(),
                    channel.getChannelId(),
                    channel.getOwnerId(),
                    manaAmount
            );
        }
    }

    private boolean cancelPayment(Payment payment, String channelOwnerId) {
        Query query = new Query(
                Criteria.where("contractFunctionDetails.contentID").is(payment.getContentId())
                        .and("contractFunctionDetails.channelOwnerId").is(channelOwnerId)
        );
        DeleteResult deleteResult = null;
        switch (payment.getPurchaseType()){
            case Purchase -> deleteResult = mongoDBService.remove(query, PayForContentTransaction.class);
            case WNPL -> deleteResult = mongoDBService.remove(query, WatchNowPayLaterTransaction.class);
        }

        if (deleteResult.getDeletedCount() == 0) return false;

        BigDecimal previousDollarAmount = payment.getDollarAmount();

        payment.setDollarAmount(BigDecimal.ZERO);
        payment.setManaAmount(BigDecimal.ZERO);
        payment.setManaToCreator(BigDecimal.ZERO);

        BigDecimal lostHypeValue = previousDollarAmount.multiply(BigDecimal.valueOf(paymentService.buyModifier)).negate();

        Query contentQuery = new Query(Criteria.where("_id").is(payment.getContentId()));
        Update contentUpdate = new Update()
                .pull("buyers", new Query(Criteria.where("buyerId").is(payment.getBuyerId())))
                .inc("hype", lostHypeValue);
        mongoDBService.updateFirst(contentQuery, contentUpdate, Content.class);
        mongoDBService.save(payment);
        messageService.cancelPaymentChannelMessage(payment.getBuyerId(), channelOwnerId, payment.getContentId());
        return true;
    }

    public Channel requestChannel(ChannelRequest channelRequest, String JWT) {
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

        isStreamerInfoValid(channelRequest.getSteamerInfo());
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
            if(!validPlatform(streamerInfo.getPlatform())){
                throw new SivantisException("Invalid Platform " + streamerInfo.getPlatform());
            }
            if(streamerInfo.getUsername().length() > 50){
                throw new SivantisException("Invalid Username " + streamerInfo.getUsername());
            }
        }

        if (!channelRequest.getChannelLogo().startsWith("data:image/")) throw new SivantisException("Invalid channel logo");

        validateImagePayload(channelRequest.getChannelLogo(), 4 * 1024 * 1024, "Selected logo file is larger than 4MB");
        String logoUrl = s3StorageService.uploadBase64Image(channelRequest.getChannelLogo(), "logos");

        var newChannel = Channel.builder()
                .channelId(ObjectId.get().toHexString())
                .channelStatus(ChannelStatus.Pending)
                .channelName(channelRequest.getChannelName())
                .scheduledChannelName(null)
                .channelLogo(logoUrl)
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


    public void resubmitChannelRequest(ResubmitChannelRequest resubmitChannelRequest, String JWT) {
        Query query = new Query(Criteria.where("channelName").is(resubmitChannelRequest.channelName()));
        var channel = mongoDBService.findOptional(query, Channel.class).orElseThrow(
                () -> new SivantisException("No channel with this id found.")
        );
        if(!channel.getOwnerId().equals(jwtService.extractUserId(JWT))){
            throw new SivantisException("You are not the owner of this channel");
        }
        if(!channel.getChannelStatus().equals(ChannelStatus.Disapproved)){
            throw new SivantisException("Request Already Submitted");
        }
        if(channel.getNextAvailableResubmitDate().isAfter(Instant.now())){
            throw new SivantisException("Resubmitting can only be done once a day");
        }
        if(resubmitChannelRequest.steamerInfo().isEmpty()){
            throw new SivantisException("Must include your live streaming info");
        }
        if(resubmitChannelRequest.steamerInfo().size() > 3){
            throw new SivantisException("Steamer info is limited to 3");
        }
        for (StreamerInfo streamerInfo : resubmitChannelRequest.steamerInfo()) {
            if(streamerInfo.getStreamerId() == null || streamerInfo.getStreamerId().isEmpty()){
                throw new SivantisException(streamerInfo.getUsername() + " on " + streamerInfo.getPlatform() + " is Invalid");
            }
            if(!validPlatform(streamerInfo.getPlatform())){
                throw new SivantisException("Invalid Platform " + streamerInfo.getPlatform());
            }
            if(streamerInfo.getUsername().length() > 50){
                throw new SivantisException("Invalid Username " + streamerInfo.getUsername());
            }
        }

        List<Criteria> streamerCriteriaList = resubmitChannelRequest.steamerInfo().stream()
                .map(streamerInfo -> Criteria.where("streamerInfo").elemMatch(
                        Criteria.where("platform").is(streamerInfo.getPlatform())
                                .and("streamerId").is(streamerInfo.getStreamerId())
                ))
                .toList();

        Criteria combinedCriteria = Criteria.where("_id").ne(channel.getChannelId())
                .orOperator(streamerCriteriaList.toArray(new Criteria[0]));

        Query existanceQuery = new Query(combinedCriteria);
        if(mongoDBService.exists(existanceQuery, Channel.class)) throw new SivantisException("Another channel already uses these account(s).");

        channel.setChannelStatus(ChannelStatus.Pending);
        channel.setStreamerInfo(resubmitChannelRequest.steamerInfo());
        mongoDBService.save(channel);
    }

    public void changeChannelName(ChangeChannelNameRequest changeChannelNameRequest, String JWT){
        Query query = new Query(Criteria.where("_id").is(changeChannelNameRequest.getChannelId()));
        var channel = mongoDBService.findOptional(query, Channel.class).orElseThrow(
                () -> new SivantisException("No channel with this id found.")
        );
        if(!channel.getOwnerId().equals(jwtService.extractUserId(JWT))){
            throw new SivantisException("You are not the owner of this channel");
        }
        if(channel.getNextAvailableChangeChannelNameDate().isAfter(Instant.now())){
            throw new SivantisException("Changing channel name can only be done once every 30 days");
        }
        if(!channel.getChannelStatus().equals(ChannelStatus.Approved)){
            throw new SivantisException("Channel must be approved before any changes can be made");
        }
        Query nameExistanceQuery = new Query(Criteria.where("channelName").is(channel.getChannelName())
                .orOperator(Criteria.where("scheduledChannelName").is(changeChannelNameRequest.getNewChannelName())));
        if(mongoDBService.exists(nameExistanceQuery, Channel.class)){
            throw new SivantisException("Channel name: " + changeChannelNameRequest.getNewChannelName() + " already taken");
        }
        channel.setNextAvailableChangeChannelNameDate(Instant.now().plus(30, ChronoUnit.DAYS));
        channel.setScheduledChannelName(changeChannelNameRequest.getNewChannelName());
        mongoDBService.save(channel);
        this.contractServiceInterface.changeChannelName(
                channel.getChannelId(),
                channel.getChannelName(),
                changeChannelNameRequest.getNewChannelName()
        );
    }

    public List<Channel> getBrowsedChannels(String approvedDate, String createdAt) {
        Query query = new Query(Criteria.where("channelStatus").is(ChannelStatus.Approved));
        if (approvedDate != null && !approvedDate.isBlank() && createdAt != null && !createdAt.isBlank()) {
            Instant parsedApprovedDate = Instant.parse(approvedDate);
            Instant parsedCreatedAt = Instant.parse(createdAt);

            Criteria paginationCriteria = new Criteria().orOperator(
                    Criteria.where("approvedDate").lt(parsedApprovedDate),
                    new Criteria().andOperator(
                            Criteria.where("approvedDate").is(parsedApprovedDate),
                            Criteria.where("createdAt").lt(parsedCreatedAt)
                    )
            );
            query.addCriteria(paginationCriteria);
        }
        query.with(Sort.by("approvedDate").descending().and(Sort.by("createdAt").descending())).limit(50);
        return mongoDBService.find(query, Channel.class);
    }

    public void deleteChannelPurchasedVideo(String contentID, String channelID, String JWT) {
        Query channelQuery = new Query(Criteria.where("_id").is(channelID));
        channelQuery.fields().include("_id").include("ownerId");
        var channel = mongoDBService.findOptional(channelQuery, Channel.class).orElseThrow(
                () -> new SivantisException("No channel with this id found.")
        );
        if(!channel.getOwnerId().equals(jwtService.extractUserId(JWT))){
            throw new SivantisException("You are not the owner of this channel");
        }

        Query contentQuery = new Query(Criteria.where("_id").is(contentID));
        contentQuery.fields().include("_id").include("contentEnum");
        var content = mongoDBService.findOptional(contentQuery, Content.class).orElseThrow(
                () -> new SivantisException("Content Not Found")
        );
        if(!content.getContentEnum().equals(ContentEnum.Inactive)){
            throw new SivantisException("Content must be Inactive to delete");
        }

        Query paymentQuery = new Query(Criteria.where("contentId").is(contentID)
                .and("buyerId").is(channelID));
        paymentQuery.fields().include("_id").include("status");
        var payment = mongoDBService.findOptional(paymentQuery, Payment.class).orElseThrow(
                () -> new SivantisException("Payment Not Found")
        );
        if(!payment.getStatus().equals(PaymentEnum.RefundedPurchase)){
            throw new SivantisException("Must be refunded to delete");
        }
        mongoDBService.remove(paymentQuery, Payment.class);
    }

    public void addStreamerInfo(String channelName, StreamerInfo streamerInfo, String JWT){
        Query query = new Query(Criteria.where("channelName").is(channelName));
        var channel = mongoDBService.findOptional(query, Channel.class).orElseThrow(
                () -> new SivantisException("No channel with this channel name found.")
        );
        if(!channel.getOwnerId().equals(jwtService.extractUserId(JWT))){
            throw new SivantisException("You are not the owner of this channel");
        }
        if(channel.getStreamerInfo().size() == 3){
            throw new SivantisException("Cannot add more");
        }
        if(!channel.getChannelStatus().equals(ChannelStatus.Approved)){
            throw new SivantisException("Channel must be approved before any changes can be made");
        }
        if(!validPlatform(streamerInfo.getPlatform())){
            throw new SivantisException("Invalid Platform " + streamerInfo.getPlatform());
        }
        if(streamerInfo.getUsername().length() > 50){
            throw new SivantisException("Invalid Username " + streamerInfo.getUsername());
        }
        Query existanceQuery = new Query(
                Criteria.where("streamerInfo").elemMatch(
                        Criteria.where("platform").is(streamerInfo.getPlatform())
                                .and("streamerId").is(streamerInfo.getStreamerId())
                )
        );

        boolean exists = mongoDBService.exists(existanceQuery, Channel.class);
        if(exists){
            throw new SivantisException("Another channel already uses " + streamerInfo.getUsername() + " on " + streamerInfo.getPlatform());
        }

        Update update = new Update().push("streamerInfo", streamerInfo);
        mongoDBService.updateFirst(query, update, Channel.class);
    }


    public void removeStreamerInfo(String channelName, int indexToRemove, String JWT){
        Query query = new Query(Criteria.where("channelName").is(channelName));
        var channel = mongoDBService.findOptional(query, Channel.class).orElseThrow(
                () -> new SivantisException("No channel with this channel name found.")
        );
        if(!channel.getOwnerId().equals(jwtService.extractUserId(JWT))){
            throw new SivantisException("You are not the owner of this channel.");
        }
        if(channel.getStreamerInfo().size() == 1){
            throw new SivantisException("Must have at least one remaining.");
        }
        if(channel.getStreamerInfo().size() <= indexToRemove){
            throw new SivantisException("Invalid Index.");
        }
        if(channel.getChannelStatus().equals(ChannelStatus.Pending)){
            throw new SivantisException("Channel must be approved before any changes can be made");
        }
        var streamerInfoToRemove = channel.getStreamerInfo().get(indexToRemove);

        Update update = new Update().pull("streamerInfo", streamerInfoToRemove);
        mongoDBService.updateFirst(query, update, Channel.class);
    }


    public void subscribeToChannel(String channelId, String JWT){
        String userId = jwtService.extractUserId(JWT);
        Query query = new Query(Criteria.where("userId").is(userId).and("channelId").is(channelId));
        if(mongoDBService.exists(query, Subscription.class)) throw new SivantisException("Already Subscribed.");

        Subscription subscription = Subscription.builder()
                .subscribedAt(Instant.now())
                .id(ObjectId.get().toHexString())
                .channelId(channelId)
                .userId(userId)
                .build();
        mongoDBService.insert(subscription);
    }

    public void unsubscribeFromChannel(String channelId, String JWT){
        String userId = jwtService.extractUserId(JWT);
        Query query = new Query(Criteria.where("userId").is(userId).and("channelId").is(channelId));
        if(!mongoDBService.exists(query, Subscription.class)) throw new SivantisException("Not Subscribed.");

        mongoDBService.remove(query, Subscription.class);
    }

    public Double pendingChannelPurchasesManaAmount(
            String channelId
    ) {
        Query query = new Query(Criteria.where("buyerId").is(channelId).and("status").is(PaymentEnum.PendingPurchase));
        List<Payment> channelPayments = mongoDBService.find(query, Payment.class);

        if (channelPayments.isEmpty()) return 0.0;

        var contentIds = channelPayments.stream()
                .map(Payment::getContentId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        Query watchQuery = new Query(Criteria.where("contentId").in(contentIds)
                .and("channelId").is(channelId));
        List<WatchNowPayLater> watchNowPayLaterList =  mongoDBService.find(watchQuery, WatchNowPayLater.class);

        Map<String, WatchNowPayLater> watchNowPayLaterByContentId = watchNowPayLaterList.stream()
                .collect(Collectors.toMap(WatchNowPayLater::getContentID, Function.identity(), (a, b) -> a));

        return channelPayments.stream()
                .mapToDouble(payment -> {
                    WatchNowPayLater watchNowPayLater = watchNowPayLaterByContentId.get(payment.getContentId());
                    if (watchNowPayLater != null) {
                        return watchNowPayLater.getManaIncrements().doubleValue() * watchNowPayLater.getPaymentsLeft();
                    } else {
                        return payment.getManaAmount().doubleValue();
                    }
                }).sum();

    }

    private Double manaAmountSpent(Double manaPrice, Double highestAverageWeeklyViewers, String contentType){
        return highestAverageWeeklyViewers * contractServiceInterface.priceOfContent(contentType) / manaPrice;
    }

    private boolean tryMarkingPaymentAsPendingPurchase(
            String paymentId,
            String channelId,
            String channelOwnerId,
            String contentId,
            Double highestAverageWeeklyViewers,
            String contentType,
            PurchaseType purchaseType
    ) {
        Double manaPrice = manaPriceService.latestValue;
        BigDecimal dollarAmount = BigDecimal.valueOf(contractServiceInterface.priceOfContent(contentType) * highestAverageWeeklyViewers);
        BigDecimal manaAmount = dollarAmount.divide(BigDecimal.valueOf(manaPrice), RoundingMode.HALF_UP);

        Query query = new Query(Criteria
                .where("_id").is(paymentId)
                .and("status").is(PaymentEnum.RefundedPurchase.name()));

        Update update = new Update()
                .set("status", PaymentEnum.PendingPurchase.name())
                .set("manaToCreator", manaAmount.multiply(new BigDecimal("0.9")))
                .set("paymentDate", Instant.now())
                .set("manaAmount", manaAmount)
                .set("dollarAmount", dollarAmount)
                .set("purchaseType", purchaseType.name());

        Payment payment = mongoDBService.findModifyAndReturnNew(query, update, Payment.class);
        if(payment == null) return false;

        Buyer newBuyer = new Buyer(channelId, manaAmount);
        Query contentQuery = new Query(Criteria.where("_id").is(contentId));
        Update contentUpdate = new Update().push("buyers").sort(Sort.by(Sort.Direction.DESC, "manaAmount")).each(newBuyer)
                .inc("hype", dollarAmount.multiply(BigDecimal.valueOf(paymentService.buyModifier)));

        mongoDBService.updateFirst(contentQuery, contentUpdate, Content.class);
        messageService.pendingPaymentChannelMessage(channelId, channelOwnerId, payment, contentId);

        return true;
    }

    private boolean tryMarkingPaymentAsPendingPurchase(
            String channelId,
            String channelOwnerId,
            String contentId,
            Double highestAverageWeeklyViewers,
            String contentType,
            PurchaseType purchaseType
    ) {
        Double manaPrice = manaPriceService.latestValue;
        BigDecimal dollarAmount = BigDecimal.valueOf(contractServiceInterface.priceOfContent(contentType) * highestAverageWeeklyViewers);
        BigDecimal manaAmount = dollarAmount.divide(BigDecimal.valueOf(manaPrice), RoundingMode.HALF_UP);

        var newPayment = Payment.builder()
                .paymentId(ObjectId.get().toHexString())
                .contentId(contentId)
                .buyerId(channelId)
                .manaAmount(manaAmount)
                .dollarAmount(dollarAmount)
                .refundDate(null)
                .paymentDate(Instant.now())
                .manaToCreator(manaAmount.multiply(new BigDecimal("0.9")))
                .status(PaymentEnum.PendingPurchase)
                .transactionHash(null)
                .purchaseType(purchaseType)
                .build();
        try {
            mongoDBService.insert(newPayment);
        } catch (DuplicateKeyException ignored){
            return false;
        }

        Buyer newBuyer = new Buyer(channelId, manaAmount);
        Query query = new Query(Criteria.where("_id").is(contentId));
        Update update = new Update().push("buyers").sort(Sort.by(Sort.Direction.DESC, "manaAmount")).each(newBuyer)
                .inc("hype", dollarAmount.multiply(BigDecimal.valueOf(paymentService.buyModifier)));

        mongoDBService.updateFirst(query, update, Content.class);
        messageService.pendingPaymentChannelMessage(channelId, channelOwnerId, newPayment, contentId);
        return true;
    }

    private boolean tryMarkingPaymentAsPendingRefund(String paymentId) {
        Query query = new Query(Criteria
                .where("_id").is(paymentId)
                .and("status").is(PaymentEnum.Purchased.name()));

        Update update = new Update()
                .set("status", PaymentEnum.PendingRefund.name()
                );

        return mongoDBService.findModifyAndReturnNew(query, update, Payment.class) != null;
    }

    private boolean validPlatform(String platform){
        return platform.equals("Youtube") || platform.equals("Twitch") || platform.equals("Kick");
    }

    private void isStreamerInfoValid(ArrayList<StreamerInfo> allStreamerInfo){
        if(allStreamerInfo == null || allStreamerInfo.isEmpty()){
            throw new SivantisException("Must include your live streaming info");
        }
        if(allStreamerInfo.size() > 3){
            throw new SivantisException("Steamer info is limited to 3");
        }
        for (StreamerInfo streamerInfo : allStreamerInfo) {
            if(streamerInfo.getStreamerId() == null || streamerInfo.getStreamerId().isEmpty()){
                throw new SivantisException(streamerInfo.getUsername() + " on " + streamerInfo.getPlatform() + " is Invalid");
            }
        }
    }

    public Double getHighestAWV(Collection<Number> numbers){
        var maxNumber = 0.0;
        for (Number number : numbers) {
            double currentNumber = number.doubleValue();
            if (currentNumber > maxNumber) {
                maxNumber = currentNumber;
            }
        }
        return maxNumber;
    }

}
