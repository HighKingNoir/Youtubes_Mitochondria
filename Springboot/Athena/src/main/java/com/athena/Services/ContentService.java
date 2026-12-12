package com.athena.Services;

import com.athena.DTO.*;
import com.athena.Exception.SivantisException;
import com.athena.Modal.Blockchain.BlockchainInteractionStatusEnum;
import com.athena.Modal.Channel.Channel;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Content.ContentEnum;
import com.athena.Modal.Content.ContentReport;
import com.athena.Modal.Job.JobType;
import com.athena.Modal.Job.Jobs;
import com.athena.Modal.Message.Message;
import com.athena.Modal.PayLater;
import com.athena.Modal.Payment.Payment;
import com.athena.Modal.TournamentEntry.TournamentEntry;
import com.athena.Modal.TournamentEntry.TournamentEntryLike;
import com.athena.Modal.User.Users;
import com.mongodb.client.result.DeleteResult;
import org.springframework.dao.DuplicateKeyException;
import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.aggregation.AggregationOptions;
import org.bson.Document;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ContentService {
    private final JwtService jwtService;
    private final MessageService messageService;
    private final MongoDBService mongoDBService;
    private final S3StorageService s3StorageService;
    private final ContractServiceInterface contractServiceInterface;

    private final Integer maxNumberOfBuyers = 50;

    @Scheduled(cron = "0 0 2 * * *", zone = "America/New_York")
    @SchedulerLock(name = "dailyCheckup", lockAtMostFor = "PT1M", lockAtLeastFor = "PT30S")
    public void dailyCheckup() {
        try {
            mongoDBService.insert(
                    Jobs.builder()
                            .jobType(JobType.DailyCheckup)
                            .build()
            );
        } catch (DuplicateKeyException ignored) {}

    }

    public Content saveCompleteContent(ContentRequest contentRequest, String JWT) throws IOException {
        contentRequestChecks(contentRequest);
        if(!isAtLeast3DaysFromToday(contentRequest.getReleaseDate())){
            throw new SivantisException("Release date must be at least 3 days from now");
        }
        if(!contentRequest.getPrivacyStatus().equals("private")){
            throw new SivantisException("Main Video must have a privacy status of 'private'");
        }
        Query query = new Query(Criteria.where("_id").is(jwtService.extractUserId(JWT)));
        query.fields().include("_id").include("personalWallet")
                .include("isViolator").include("rank")
                .include("contentCreatorPending").include("isContentCreator");
        Users user = mongoDBService.findOptional(query, Users.class).orElseThrow(
                () -> new SivantisException("User not found")
        );
        if(user.getPersonalWallet() == null){
            throw new SivantisException("Must have a personal wallet on file");
        }
        var Content = mapContentRequest(contentRequest, user.getUserId(),user.getIsViolator());
        switch (Content.getContentType()) {
            case "Short Film" -> Content.setDuration(isGreaterThanTenMinutes(contentRequest.getDuration()));
            case "Movie" -> Content.setDuration(isGreaterThanOneHourAndFifteenMinutes(contentRequest.getDuration()));
            case "Sport", "Concert" -> {
                if (!contentRequest.getLiveBroadcastContent().equals("upcoming")) {
                    throw new SivantisException("Selected video must be a upcoming livestream");
                }
            }
        }
        Content.setContentEnum(ContentEnum.PendingConfirmation);
        if(isAuction(Content.getContentType())){
            contractServiceInterface.createNewAuction(Content.getContentId(), Content.getNumbBidders(), Content.getStartingCost(), user.getPersonalWallet());
            if(contentRequest.getLiveBroadcastContent().equals("none")){
                Content.setDuration(isGreaterThanTenMinutes(contentRequest.getDuration()));
            }
        }
        else {
            if (isNotYetCreatorOrPending(user)) {
                Content.setPendingCreatorApproval(true);
                if (isNotContentCreator(user.getUserId())) {
                    contractServiceInterface.addContentCreator(user.getUserId(), user.getPersonalWallet(), user.getRank());
                }
            } else if (!user.isContentCreator()) {
                Content.setPendingCreatorApproval(true);
            } else {
                Content.setContentEnum(ContentEnum.Active);
                Content.setActiveDate(Instant.now());
            }
        }
        Content.setIsComplete(true);
        mongoDBService.insert(Content);
        Update update = new Update().inc("videosPosted");
        mongoDBService.findAndModify(query, update, Users.class);
        return Content;
    }

    public void completeVideo(CompleteVideoRequest completeVideoRequest, String JWT){
        if(!completeVideoRequest.privacyStatus().equals("private")){
            throw new SivantisException("Main Video must have a privacy status of 'private'");
        }
        Query query = new Query(Criteria.where("_id").is(completeVideoRequest.contentID()));
        var content = mongoDBService.findOptional(query, Content.class).orElseThrow(
                () -> new SivantisException("Content not found")
        );
        var userID = jwtService.extractUserId(JWT);
        if(!content.getCreatorId().equals(userID)){
            throw new SivantisException("You are not the owner of this video");
        }
        if(content.getIsComplete()){
            throw new SivantisException("Video is already complete");
        }
        Duration validatedDuration = null;
        if(content.getContentType().equals("Short Film")){
            validatedDuration = isGreaterThanTenMinutes(completeVideoRequest.duration());
        }
        else if (content.getContentType().equals("Movie")) {
            validatedDuration = isGreaterThanOneHourAndFifteenMinutes(completeVideoRequest.duration());
        }
        Query userQuery = new Query(Criteria.where("_id").is(userID));
        Update userUpdate = new Update().inc("allowedDevelopingVideos", 1);
        mongoDBService.updateFirst(userQuery, userUpdate, Users.class);

        Update update = new Update()
                .set("youtubeMainVideoID", completeVideoRequest.youtubeMainVideoID())
                .set("isComplete", true)
                .set("duration", validatedDuration);
        try {
            mongoDBService.updateFirst(query, update, Content.class);
        } catch (DuplicateKeyException e) {
            throw new SivantisException("A user published a video with this YouTube ID already");
        }
    }


    public Content saveInDevelopmentContent(ContentRequest contentRequest, String JWT) throws IOException {
        contentRequestChecks(contentRequest);
        if(!isAtLeastOneWeekFromToday(contentRequest.getReleaseDate())){
            throw new SivantisException("Release date must be at least a week from now");
        }
        Query query = new Query(Criteria.where("_id").is(jwtService.extractUserId(JWT)));
        query.fields().include("_id").include("personalWallet")
                .include("isViolator").include("rank")
                .include("contentCreatorPending").include("isContentCreator")
                .include("allowedDevelopingVideos");

        var User = mongoDBService.findOptional(query, Users.class).orElseThrow(
                () -> new SivantisException("User not found")
        );
        if(User.getIsViolator()){
            throw new SivantisException("You're ability to create new In Development Builds has temporarily been revoked");
        }
        if(User.getAllowedDevelopingVideos() < 1){
            throw new SivantisException("You don't have any available Development Tokens left");
        }
        if(User.getPersonalWallet().isEmpty()){
            throw new SivantisException("Must have a personal wallet on file");
        }
        if(!contentRequest.getLiveBroadcastContent().equals("none")){
            throw new SivantisException("Selected video cannot be a livestream");
        }
        var Content = mapContentRequest(contentRequest,User.getUserId(), false);
        Content.setContentEnum(ContentEnum.PendingConfirmation);
        if(isAuction(Content.getContentType())){
            contractServiceInterface.createNewAuction(Content.getContentId(), Content.getNumbBidders(), Content.getStartingCost(), User.getPersonalWallet());
        }
        else {
            if (isNotYetCreatorOrPending(User)) {
                Content.setPendingCreatorApproval(true);

                if (isNotContentCreator(User.getUserId())) {
                    contractServiceInterface.addContentCreator(User.getUserId(), User.getPersonalWallet(), User.getRank());
                }
            } else if (!User.isContentCreator()) {
                Content.setPendingCreatorApproval(true);
            } else {
                // User is already a content creator
                Content.setContentEnum(ContentEnum.Active);
                Content.setActiveDate(Instant.now());
            }
        }
        Content.setIsComplete(false);
        mongoDBService.save(Content);
        Update update = new Update().inc("videosPosted")
                .inc("allowedDevelopingVideos", -1);
        mongoDBService.findAndModify(query, update, Users.class);
        return Content;
    }

    public void editVideo(EditVideoRequest editVideoRequest, String JWT){
        Query query = new Query(Criteria.where("_id").is(editVideoRequest.contentID()));
        query.fields().include("_id").include("creatorId");
        var content = mongoDBService.findOptional(query, Content.class).orElseThrow(
                () -> new SivantisException("Content not found")
        );
        if(!content.getCreatorId().equals(jwtService.extractUserId(JWT))){
            throw new SivantisException("You are not the owner of this video");
        }
        if(editVideoRequest.description().length() > 5000){
            throw new SivantisException("The description exceeds the character limit of " + 5000);
        }
        if(editVideoRequest.contentName().length() > 100){
            throw new SivantisException("The title exceeds the character limit of " + 100);
        }
        Update update = new Update()
                .set("contentName", editVideoRequest.contentName())
                .set("description", editVideoRequest.description())
                .set("youtubeTrailerVideoID", editVideoRequest.youtubeTrailerVideoID());
        mongoDBService.updateFirst(query, update, Content.class);
    }

    public void deleteCreatedContent(String JWT, String contentID){
        Query query = new Query(Criteria.where("_id").is(contentID));
        query.fields().include("_id").include("creatorId").include("contentEnum");
        var content = mongoDBService.findOptional(query, Content.class).orElseThrow(
                () -> new SivantisException("Content not found")
        );
        if(!content.getCreatorId().equals(jwtService.extractUserId(JWT))){
            throw new SivantisException("You are not the owner of this video");
        }
        if(!content.getContentEnum().equals(ContentEnum.Inactive)){
            throw new SivantisException("Content must be Inactive to delete");
        }
        Query paymentQuery = new Query(Criteria.where("contentId").is(contentID));
        mongoDBService.remove(query, Content.class);
        mongoDBService.remove(paymentQuery, Payment.class);
    }

    public void reactivateContent(ReactivateContentRequest reactivateContentRequest, String JWT) {
        Query query = new Query(Criteria
                .where("_id").is(reactivateContentRequest.contentID())
                .and("contentEnum").is(ContentEnum.Inactive.name()));
        var content = mongoDBService.findOptional(query, Content.class).orElseThrow(
                () -> new SivantisException("Content not found")
        );
        var userID = jwtService.extractUserId(JWT);
        if(!content.getCreatorId().equals(userID)){
            throw new SivantisException("You are not the owner of this video");
        }
        if(!isAtLeast3DaysFromToday(reactivateContentRequest.releaseDate())){
            throw new SivantisException("Release date must be at least 3 days from now");
        }
        if(content.getContentType().equals("Sport") || content.getContentType().equals("Concert")){
            throw new SivantisException("Cannot reactivate video type of Sport OR Concert");
        }

        Query userQuery = new Query(Criteria.where("_id").is(userID));
        query.fields().include("_id").include("isViolator").include("personalWallet");
        var user = mongoDBService.findOptional(userQuery, Users.class).orElseThrow(
                () -> new SivantisException("User not found")
        );
        if(isAuction(content.getContentType())){
            if(reactivateContentRequest.numbBidders() < 1 || reactivateContentRequest.numbBidders() > maxNumberOfBuyers){
                throw new SivantisException("The number of bidders should be between: 1 and " + maxNumberOfBuyers);
            } else if (reactivateContentRequest.startingCost() < 5) {
                throw new SivantisException("The cost of this Auction should be greater than 5");
            }
            content.setNumbBidders(reactivateContentRequest.numbBidders());
            content.setStartingCost(reactivateContentRequest.startingCost());
            contractServiceInterface.reactivateAuction(content, user.getPersonalWallet());
            content.setContentEnum(ContentEnum.PendingConfirmation);
        } else {
            content.setContentEnum(ContentEnum.Active);
            content.setActiveDate(Instant.now());
        }

        content.setBuyers(new ArrayList<>());
        content.setHype(BigDecimal.ZERO);
        content.setSentEmails(false);
        content.setContentReports(new ArrayList<>());
        if(user.getIsViolator()){
            content.setIsViolator(true);
        }
        content.setReleaseDate(convertToLocalDate(reactivateContentRequest.releaseDate()));
        mongoDBService.save(content);
    }

    public void sentVideos(SentVideoRequest sentVideoRequest, String JWT){
        Query query = new Query(Criteria.where("_id").is(sentVideoRequest.contentID()));
        query.fields().include("_id").include("creatorId");
        var content = mongoDBService.findOptional(query, Content.class).orElseThrow(
                () -> new SivantisException("Content not found")
        );
        if(!content.getCreatorId().equals(jwtService.extractUserId(JWT))){
            throw new SivantisException("You are not the owner of this content");
        }
        if(hasNotSentEmails(content.getContentId())){
            Query messageQuery = new Query(Criteria.where("_id").is(sentVideoRequest.messageID()));
            Update update = new Update().set("hasRead", true);
            mongoDBService.findAndModify(messageQuery, update, Message.class);
            messageService.sentVideo(List.of(content));
        }
    }

    private boolean hasNotSentEmails(String contentId) {
        Query query = new Query(Criteria
                .where("_id").is(contentId)
                .and("sentEmails").is(false));

        Update update = new Update()
                .set("sentEmails", true);

        Content updatedContent = mongoDBService.findModifyAndReturnNew(query, update, Content.class);
        return updatedContent != null;
    }

    public void reportVideo(ReportVideoRequest reportVideoRequest, String JWT) {
        if(reportVideoRequest.report().isEmpty() || reportVideoRequest.report().length() > 300){
            throw new SivantisException("Invalid Report Description");
        }
        Query query = new Query(Criteria.where("_id").is(reportVideoRequest.contentID()));
        query.fields().include("_id").include("contentEnum").include("contentType")
                .include("numbBidders").include("contentReports").include("buyers");
        var content = mongoDBService.findOptional(query, Content.class).orElseThrow(
                () -> new SivantisException("Content not found")
        );
        if(!content.getContentEnum().equals(ContentEnum.InProgress)){
            throw new SivantisException("This video is no longer In Progress");
        }
        String userID = jwtService.extractUserId(JWT);
        if (content.getContentReports().stream().anyMatch(report -> report.getReporterId().equals(userID))) {
            throw new SivantisException("Already Submitted A Report For This Video");
        }

        if(!isAuction(content.getContentType())){
            Query channelQuery = new Query(Criteria.where("ownerId").is(userID));
            channelQuery.fields().include("_id");
            Channel channel = mongoDBService.findOne(channelQuery, Channel.class);
            if(content.getBuyers().stream().noneMatch(buyer -> buyer.getBuyerId().equals(channel.getChannelId()))){
                throw new SivantisException("Not a Buyer");
            }
        }
        else if(content.getBuyers().stream().noneMatch(buyer -> buyer.getBuyerId().equals(userID))){
            throw new SivantisException("Not a Buyer");
        }

        var report = buildReport(reportVideoRequest.report() ,userID);
        content.getContentReports().add(report);
        int buyerCount = content.getBuyers().size();
        int reportCount = content.getContentReports().size();

        double reportRate = ((double) reportCount / buyerCount) * 100.0;
        Update update = new Update()
                .addToSet("contentReports", report)
                .set("reportRate", reportRate);
        mongoDBService.updateFirst(query, update, Content.class);
    }

    public void addToPayLater(String contentId, String JWT){
        String userId = jwtService.extractUserId(JWT);
        Query query = new Query(Criteria.where("userId").is(userId).and("contentId").is(contentId));
        if (mongoDBService.exists(query, Users.class)) throw new SivantisException("Pay Later already exists");

        PayLater payLater = PayLater.builder()
                .payLaterId(ObjectId.get().toHexString())
                .contentId(contentId)
                .userId(userId)
                .addedAt(Instant.now())
                .build();
        mongoDBService.insert(payLater);
    }

    public void removeFromPayLater(String contentId, String JWT){
        String userId = jwtService.extractUserId(JWT);
        Query query = new Query(Criteria.where("userId").is(userId).and("contentId").is(contentId));
        mongoDBService.remove(query, PayLater.class);
    }

    public TournamentEntry submitTournamentEntry(TournamentEntryRequest tournamentEntryRequest, String jwt) throws IOException {
        String type = tournamentEntryRequest.getType();
        if (!type.equals("Untitled") && !type.equals("Sats")) throw new SivantisException("Invalid Tournament Type");
        String userId = jwtService.extractUserId(jwt);
        TournamentEntry tournamentEntry = TournamentEntry.builder()
                .tournamentEntryId(ObjectId.get().toHexString())
                .youtubeLogo(s3StorageService.downloadAndSaveImage(tournamentEntryRequest.getYoutubeLogo(), getPfpS3Key(tournamentEntryRequest.getYoutubeLogo())))
                .userId(userId)
                .type(type)
                .likes(0)
                .name(tournamentEntryRequest.getName())
                .createdAt(Instant.now())
                .build();
        mongoDBService.insert(tournamentEntry);
        return tournamentEntry;
    }

    public List<TournamentEntry> getSeededEntries(String seed, int safePage, int safeSize) {
        AggregationOperation addKey = ctx -> new Document("$addFields",
                new Document("_k", new Document("$toHashedIndexKey",
                        new Document("$concat", List.of(
                                new Document("$literal", seed),
                                new Document("$toString", "$_id"))))));

        Aggregation agg = Aggregation.newAggregation(
                        addKey,
                        Aggregation.sort(Sort.by("_k", "_id")),
                        Aggregation.skip((long) safePage * safeSize),
                        Aggregation.limit(safeSize))
                .withOptions(AggregationOptions.builder().allowDiskUse(true).build());

        return mongoDBService
                .aggregate(agg, TournamentEntry.class, TournamentEntry.class)
                .getMappedResults();
    }

    public boolean toggleLike(String tournamentEntryId, String userId) {
        try {
            TournamentEntryLike like = TournamentEntryLike.builder()
                    .tournamentEntryId(tournamentEntryId)
                    .userId(userId)
                    .createdAt(Instant.now())
                    .build();
            mongoDBService.insert(like);

            incrementLikes(tournamentEntryId, 1);
            return true; // now liked
        } catch (DuplicateKeyException ex) {
            Query deleteQuery = Query.query(
                    Criteria.where("tournamentEntryId").is(tournamentEntryId)
                            .and("userId").is(userId)
            );
            DeleteResult result = mongoDBService.remove(deleteQuery, TournamentEntryLike.class);

            if (result.getDeletedCount() > 0) {
                incrementLikes(tournamentEntryId, -1);
            }
            return false; // like removed
        }
    }

    private void incrementLikes(String tournamentEntryId, int delta) {
        Query query = Query.query(Criteria.where("_id").is(tournamentEntryId));
        Update update = new Update().inc("likes", delta);
        mongoDBService.updateFirst(query, update, TournamentEntry.class);
    }

    public List<Content> getFeed(FeedData feedData) {
        Query query = new Query(Criteria.where("contentEnum").is(ContentEnum.Active));

        if ("MostHyped".equals(feedData.feedType())) {
            Criteria hypeCriteria = Criteria.where("hype").gt(BigDecimal.ZERO);

            if (feedData.hypeValue() != null && feedData.activeDate() != null && !feedData.activeDate().isBlank()) {
                Instant parsedActiveDate = Instant.parse(feedData.activeDate());

                Criteria paginationCriteria = new Criteria().orOperator(
                        Criteria.where("hype").lt(feedData.hypeValue()),
                        new Criteria().andOperator(
                                Criteria.where("hype").is(feedData.hypeValue()),
                                Criteria.where("activeDate").lt(parsedActiveDate)
                        )
                );
                query.addCriteria(new Criteria().andOperator(hypeCriteria, paginationCriteria));
            } else {
                query.addCriteria(hypeCriteria);
            }

            query.with(Sort.by("hype").descending().and(Sort.by("activeDate").descending())).limit(50);
            return mongoDBService.find(query, Content.class);
        }

        if ("UpcomingReleases".equals(feedData.feedType())) {
            if (feedData.releaseDate() != null && feedData.activeDate() != null && !feedData.activeDate().isBlank()) {
                LocalDate parsedReleaseDate = LocalDate.parse(feedData.releaseDate());
                Instant parsedActiveDate = Instant.parse(feedData.activeDate());

                Criteria paginationCriteria = new Criteria().orOperator(
                        Criteria.where("releaseDate").gt(parsedReleaseDate),
                        new Criteria().andOperator(
                                Criteria.where("releaseDate").is(parsedReleaseDate),
                                Criteria.where("activeDate").gt(parsedActiveDate)
                        )
                );

                if (feedData.hypeValue() != null) {
                    paginationCriteria = new Criteria().orOperator(
                            Criteria.where("releaseDate").gt(parsedReleaseDate),
                            new Criteria().andOperator(
                                    Criteria.where("releaseDate").is(parsedReleaseDate),
                                    Criteria.where("activeDate").gt(parsedActiveDate)
                            ),
                            new Criteria().andOperator(
                                    Criteria.where("releaseDate").is(parsedReleaseDate),
                                    Criteria.where("activeDate").is(parsedActiveDate),
                                    Criteria.where("hype").lt(feedData.hypeValue())
                            )
                    );
                }
                query.addCriteria(paginationCriteria);
            }

            query.with(Sort.by("releaseDate").ascending()
                    .and(Sort.by("activeDate").ascending())
                    .and(Sort.by("hype").descending())).limit(50);
            return mongoDBService.find(query, Content.class);
        }

        if (feedData.feedType() == null || feedData.feedType().isEmpty()) {
            if (feedData.activeDate() != null && !feedData.activeDate().isBlank()) {
                Instant parsedActiveDate = Instant.parse(feedData.activeDate());

                if (feedData.hypeValue() != null) {
                    Criteria paginationCriteria = new Criteria().orOperator(
                            Criteria.where("activeDate").lt(parsedActiveDate),
                            new Criteria().andOperator(
                                    Criteria.where("activeDate").is(parsedActiveDate),
                                    Criteria.where("hype").lt(feedData.hypeValue())
                            )
                    );
                    query.addCriteria(paginationCriteria);
                } else {
                    query.addCriteria(Criteria.where("activeDate").lt(parsedActiveDate));
                }
            }

            query.with(Sort.by("activeDate").descending().and(Sort.by("hype").descending())).limit(50);
            return mongoDBService.find(query, Content.class);
        }

        if (feedData.activeDate() != null && !feedData.activeDate().isBlank()) {
            Instant parsedActiveDate = Instant.parse(feedData.activeDate());
            query.addCriteria(Criteria.where("activeDate").lt(parsedActiveDate));
        }

        String contentType = switch (feedData.feedType()) {
            case "Innovations" -> "Innovation";
            case "Inventions" -> "Invention";
            case "ShortFilms" -> "Short Film";
            case "Sports" -> "Sport";
            case "Movies" -> "Movie";
            case "Concerts" -> "Concert";
            default -> throw new SivantisException("Invalid Content Type: " + feedData.feedType());
        };
        query.addCriteria(Criteria.where("contentType").is(contentType));

        query.with(Sort.by("activeDate").descending()).limit(50);
        return mongoDBService.find(query, Content.class);
    }

    private void contentRequestChecks(ContentRequest contentRequest){
        switch(contentRequest.getContentType()){
            case "Innovation", "Invention", "Short Film", "Sport", "Movie", "Concert" -> {}
            case null, default -> throw new SivantisException("Invalid Content Type");
        }

        if(isAuction(contentRequest.getContentType())){
            if(contentRequest.getNumbBidders() < 1 || contentRequest.getNumbBidders() > maxNumberOfBuyers){
                throw new SivantisException("The number of bidders should be between: 1 and " + maxNumberOfBuyers);
            } else if (contentRequest.getStartingCost() < 5) {
                throw new SivantisException("The cost of this Auction should be greater than 5");
            }
        }
        if(contentRequest.getDescription().length() > 5000){
            throw new SivantisException("The description exceeds the character limit of " + 5000);
        }
        if(contentRequest.getContentName().length() > 100){
            throw new SivantisException("The title exceeds the character limit of " + 100);
        }
    }

    private Content mapContentRequest(ContentRequest contentRequest, String userID, Boolean isViolator) throws IOException {
        String contentId = ObjectId.get().toHexString();
        return Content.builder()
                .contentId(contentId)
                .contentName(contentRequest.getContentName())
                .description(contentRequest.getDescription())
                .numbBidders(contentRequest.getNumbBidders())
                .startingCost(contentRequest.getStartingCost())
                .lastPrivacyCheck(Instant.now())
                .lastDailyCheckAt(Instant.now())
                .youtubeTrailerVideoID(contentRequest.getYoutubeTrailerVideoID())
                .youtubeMainVideoID(contentRequest.getYoutubeMainVideoID())
                .thumbnail(s3StorageService.downloadAndSaveImage(contentRequest.getThumbnail(), "thumbnail-" + contentId))
                .createdDate(Instant.now())
                .contentType(contentRequest.getContentType())
                .releaseDate(convertToLocalDate(contentRequest.getReleaseDate()))
                .creatorId(userID)
                .buyers(new ArrayList<>())
                .hype(BigDecimal.ZERO)
                .pendingCreatorApproval(false)
                .youtubeUsername(contentRequest.getYoutubeUsername())
                .youtubeProfilePicture(s3StorageService.downloadAndSaveImage(contentRequest.getYoutubeProfilePicture(), getPfpS3Key(contentRequest.getYoutubeProfilePicture())))
                .isViolator(isViolator)
                .sentEmails(false)
                .activeDate(null)
                .contentReports(new ArrayList<>())
                .dailyCheckupStatus(BlockchainInteractionStatusEnum.Awaiting)
                .build();
    }

    public String getPfpS3Key(String imageUrl) {
        // 1. Remove YouTube's sizing/formatting parameter suffix
        // e.g., "https://yt3.ggpht.com/ytc/AIdro_x...=s88-c" -> "https://yt3.ggpht.com/ytc/AIdro_x..."
        String normalizedUrl = imageUrl.replaceAll("=s\\d+.*$", "");

        // 2. Generate a clean SHA-256 hash key for S3 storage
        return "pfp-" + sha256(normalizedUrl);
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm unavailable", e);
        }
    }

    private ContentReport buildReport(String report , String userID) {
        return ContentReport.builder()
                .report(report)
                .reporterId(userID)
                .timeStamp(Instant.now())
                .build();
    }

    private Duration isGreaterThanOneHourAndFifteenMinutes(String isoDuration) {
        Duration duration = Duration.parse(isoDuration);
        Duration oneHourFifteenMinutes = Duration.ofHours(1).plusMinutes(15);

        if(duration.compareTo(oneHourFifteenMinutes) < 0){
            throw new SivantisException("Content Must be at least an Hour and 15 minutes");
        }
        return duration;
    }

    private LocalDate convertToLocalDate(DateInfo dateInfo) {
        String dateString = String.format("%04d-%02d-%02d", dateInfo.year(), dateInfo.month(), dateInfo.day());
        return LocalDate.parse(dateString, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }

    private boolean isAtLeast3DaysFromToday(DateInfo dateInfo) {
        if(isNotValidDate(dateInfo)){
            throw new SivantisException("Invalid release date");
        }
        LocalDate currentDate = LocalDate.now();
        LocalDate dateInfoDate = LocalDate.of(dateInfo.year(), dateInfo.month(), dateInfo.day());

        LocalDate threeDaysFromNow = currentDate.plusDays(3);

        return dateInfoDate.isAfter(threeDaysFromNow) || dateInfoDate.isEqual(threeDaysFromNow);
    }

    private boolean isNotYetCreatorOrPending(Users user) {
        return !user.isContentCreator() && !user.isContentCreatorPending();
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

    private Duration isGreaterThanTenMinutes(String isoDuration) {
        Duration duration = Duration.parse(isoDuration);
        Duration tenMinutes = Duration.ofMinutes(10);

        if(duration.compareTo(tenMinutes) < 0){
            throw new SivantisException("Content Must be at least 10 minutes");
        }
        return duration;
    }

    private boolean isAtLeastOneWeekFromToday(DateInfo dateInfo) {
        if(isNotValidDate(dateInfo)){
            throw new SivantisException("Invalid release date");
        }
        LocalDate currentDate = LocalDate.now();
        LocalDate dateInfoDate = LocalDate.of(dateInfo.year(), dateInfo.month(), dateInfo.day());

        LocalDate weekFromNow = currentDate.plusWeeks(1);

        return dateInfoDate.isAfter(weekFromNow) || dateInfoDate.isEqual(weekFromNow);
    }

    private boolean isNotValidDate(DateInfo dateInfo) {
        try {
            String dateString = String.format("%04d-%02d-%02d", dateInfo.year(), dateInfo.month(), dateInfo.day());
            LocalDate date = LocalDate.parse(dateString, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            return false;
        } catch (DateTimeParseException e) {
            return true;
        }
    }

    private boolean isAuction(String contentType){
        return contentType.equals("Invention") || contentType.equals("Innovation");
    }

}
