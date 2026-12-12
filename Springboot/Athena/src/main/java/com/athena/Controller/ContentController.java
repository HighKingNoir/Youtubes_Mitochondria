package com.athena.Controller;

import com.athena.DTO.*;
import com.athena.Exception.SivantisException;
import com.athena.Modal.Content.Content;
import com.athena.Modal.PayLater;
import com.athena.Modal.TournamentEntry.TournamentEntry;
import com.athena.Modal.TournamentEntry.TournamentEntryLike;
import com.athena.Services.ContentService;
import com.athena.Services.JwtService;
import com.athena.Services.MongoDBService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.MongoExpression;
import org.springframework.data.mongodb.core.aggregation.AddFieldsOperation;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.limit;

@RestController
@RequiredArgsConstructor
@RequestMapping("/Content")
public class ContentController {
    private final JwtService jwtService;
    private final ContentService contentService;
    private final MongoDBService mongoDBService;

    @GetMapping("/Created")
    public ResponseEntity<List<Content>> getCreatedContent(
            @RequestParam(required = false) String activeDate,
            @RequestParam(required = false) String createdDate,
            @RequestHeader("Authorization") String jwt
    ) {
        String userId = jwtService.extractUserId(jwt);
        Query query = new Query(Criteria.where("creatorId").is(userId));

        if (activeDate != null && !activeDate.isBlank() && createdDate != null && !createdDate.isBlank()) {
            Instant parsedActiveDate = Instant.parse(activeDate);
            Instant parsedCreatedDate = Instant.parse(createdDate);

            Criteria paginationCriteria = new Criteria().orOperator(
                    Criteria.where("activeDate").lt(parsedActiveDate),
                    new Criteria().andOperator(
                            Criteria.where("activeDate").is(parsedActiveDate),
                            Criteria.where("createdDate").lt(parsedCreatedDate)
                    )
            );
            query.addCriteria(paginationCriteria);
        }
        query.with(Sort.by("activeDate").descending().and(Sort.by("createdDate").descending())).limit(50);

        return new ResponseEntity<>(mongoDBService.find(query, Content.class), HttpStatus.OK);
    }

    @PatchMapping("/Report")
    public ResponseEntity<String> reportVideo(@RequestBody ReportVideoRequest reportVideoRequest, @RequestHeader("Authorization") String jwt){
        contentService.reportVideo(reportVideoRequest, jwt);
        return new ResponseEntity<>("Video Successfully Reported", HttpStatus.OK);
    }

    @PatchMapping("/SentEmails")
    public ResponseEntity<String> sentEmails(@RequestBody SentVideoRequest sentVideoRequest, @RequestHeader("Authorization") String jwt) {
        contentService.sentVideos(sentVideoRequest, jwt);
        return new ResponseEntity<>("Emails Sent", HttpStatus.OK);
    }

    @GetMapping("/PayLater")
    public ResponseEntity<List<Content>> getPayLaterList(
            @RequestHeader("Authorization") String jwt
    ) {
        String userId = jwtService.extractUserId(jwt);

        AddFieldsOperation convertContentIdStage = AddFieldsOperation.builder()
                .addField("contentObjectId")
                .withValue(MongoExpression.create("{$toObjectId: '$contentId'}"))
                .build();

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("userId").is(userId)),
                Aggregation.sort(Sort.Direction.DESC, "addedAt"),
                limit(250),
                convertContentIdStage,
                Aggregation.lookup("content", "contentObjectId", "_id", "contentInfo"),
                Aggregation.unwind("$contentInfo"),
                Aggregation.replaceRoot("$contentInfo")
        );

        List<Content> content = mongoDBService.aggregate(aggregation, PayLater.class, Content.class).getMappedResults();
        return new ResponseEntity<>(content, HttpStatus.OK);
    }

    @GetMapping("/PayLater/Exist")
    public ResponseEntity<Boolean> getPayLaterExistence(
            @RequestParam() String contentId,
            @RequestHeader("Authorization") String jwt
    ) {
        String userId = jwtService.extractUserId(jwt);
        Query query = new Query(Criteria.where("userId").is(userId).and("contentId").is(contentId));
        return new ResponseEntity<>(mongoDBService.exists(query, PayLater.class), HttpStatus.OK);
    }

    @GetMapping("/PayLater/Check")
    public ResponseEntity<List<String>> getPayLater(
            @RequestParam() ArrayList<String> contentIds,
            @RequestHeader("Authorization") String jwt
    ) {
        if (contentIds == null || contentIds.isEmpty() || contentIds.size() > 50) return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        String userId = jwtService.extractUserId(jwt);
        Query query = new Query(Criteria.where("userId").is(userId).and("contentId").in(contentIds));
        query.fields().include("contentId").include("_id");
        List<PayLater> payLaterList = mongoDBService.find(query, PayLater.class);
        List<String> contentOnList = payLaterList.stream().map(PayLater::getContentId).toList();

        return new ResponseEntity<>(contentOnList, HttpStatus.OK);
    }

    @PostMapping("/PayLater/Add")
    public ResponseEntity<String> addPayLater(
            @RequestParam() String contentId,
            @RequestHeader("Authorization") String jwt
    ) {
        contentService.addToPayLater(contentId, jwt);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PostMapping("/PayLater/Remove")
    public ResponseEntity<String> removePayLater(
            @RequestParam() String contentId,
            @RequestHeader("Authorization") String jwt
    ) {
        contentService.removeFromPayLater(contentId, jwt);

        return new ResponseEntity<>(HttpStatus.OK);
    }

    @GetMapping("/PayLater/Count")
    public ResponseEntity<Long> payLaterCount(
            @RequestHeader("Authorization") String jwt
    ) {
        Query query = new Query(Criteria.where("userId").is(jwtService.extractUserId(jwt)));
        return new ResponseEntity<>(mongoDBService.count(query, PayLater.class),HttpStatus.OK);
    }

    @PostMapping("/Complete")
    public ResponseEntity<Content> createCompleteContent(@RequestBody @Valid ContentRequest contentRequest, @RequestHeader("Authorization") String jwt) throws IOException {
        return new ResponseEntity<>(contentService.saveCompleteContent(contentRequest, jwt), HttpStatus.CREATED);
    }

    @GetMapping("/Tournament")
    public ResponseEntity<List<TournamentEntry>> getTournamentEntries(
            @RequestParam(required = false) String createdAt,
            @RequestHeader("Authorization") String jwt
    ) {
        String userId = jwtService.extractUserId(jwt);
        Query query = new Query(Criteria.where("userId").is(userId));

        if (createdAt != null && !createdAt.isBlank()) {
            Instant parsedCreatedAt = Instant.parse(createdAt);
            query.addCriteria(Criteria.where("createdAt").lt(parsedCreatedAt));
        }
        query.with((Sort.by("createdAt").descending())).limit(50);

        return new ResponseEntity<>(mongoDBService.find(query, TournamentEntry.class), HttpStatus.OK);
    }

    @PostMapping("/Tournament/Submit")
    public ResponseEntity<TournamentEntry> submitTournamentEntry(@RequestBody @Valid TournamentEntryRequest tournamentEntryRequest, @RequestHeader("Authorization") String jwt) throws IOException {
        return new ResponseEntity<>(contentService.submitTournamentEntry(tournamentEntryRequest, jwt), HttpStatus.CREATED);
    }

    @PostMapping("/Tournament/{entryId}")
    public ResponseEntity<Boolean> toggleLike(@PathVariable String entryId, @RequestHeader("Authorization") String jwt) {
        return new ResponseEntity<>(contentService.toggleLike(entryId, jwtService.extractUserId(jwt)), HttpStatus.CREATED);
    }

    @GetMapping("/Tournament/Check")
    public ResponseEntity<List<String>> getTournamentLikes(
            @RequestParam() ArrayList<String> tournamentEntryIds,
            @RequestHeader("Authorization") String jwt
    ) {
        if (tournamentEntryIds == null || tournamentEntryIds.isEmpty() || tournamentEntryIds.size() > 50) return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        String userId = jwtService.extractUserId(jwt);
        Query query = new Query(Criteria.where("userId").is(userId).and("tournamentEntryId").in(tournamentEntryIds));
        query.fields().include("tournamentEntryId").include("_id");
        List<String> likedTournamentEntries = mongoDBService.find(query, TournamentEntryLike.class).stream().map(TournamentEntryLike::getTournamentEntryId).toList();
        return new ResponseEntity<>(likedTournamentEntries, HttpStatus.OK);
    }

    @PostMapping("/InDevelopment")
    public ResponseEntity<Content> inDevelopment(@RequestBody @Valid ContentRequest contentRequest, @RequestHeader("Authorization") String jwt) throws IOException {
        return new ResponseEntity<>(contentService.saveInDevelopmentContent(contentRequest, jwt), HttpStatus.CREATED);
    }

    @PutMapping("/Edit")
    public ResponseEntity<String> editVideo(@RequestBody @Valid EditVideoRequest editVideoRequest, @RequestHeader("Authorization") String jwt){
        contentService.editVideo(editVideoRequest, jwt);
        return new ResponseEntity<>("Video Changes Successful", HttpStatus.OK);
    }

    @PutMapping("/Complete/InDevelopment")
    public ResponseEntity<String> completeVideo(@RequestBody @Valid CompleteVideoRequest completeVideoRequest, @RequestHeader("Authorization") String jwt){
        contentService.completeVideo(completeVideoRequest, jwt);
        return new ResponseEntity<>("Video Successfully Completed", HttpStatus.OK);
    }

    @PutMapping("/Reactivate")
    public ResponseEntity<String> reactivateContent(@RequestBody ReactivateContentRequest reactivateContentRequest, @RequestHeader("Authorization") String jwt) {
        contentService.reactivateContent(reactivateContentRequest, jwt);
        return new ResponseEntity<>("Content Reactivated", HttpStatus.ACCEPTED);
    }

    @DeleteMapping("/Delete/{contentID}")
    public ResponseEntity<String> deleteVideo(@RequestHeader("Authorization") String jwt, @PathVariable String contentID){
        contentService.deleteCreatedContent(jwt, contentID);
        return new ResponseEntity<>("Video Successfully Deleted", HttpStatus.OK);
    }

}
