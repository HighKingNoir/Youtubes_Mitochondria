package com.athena.Controller;

import com.athena.DTO.FeedData;
import com.athena.DTO.PaymentWithContent;
import com.athena.DTO.PurchasePageResponse;
import com.athena.Exception.SivantisException;
import com.athena.Modal.Channel.Channel;
import com.athena.Modal.Channel.ChannelStatus;
import com.athena.Modal.Channel.Subscription;
import com.athena.Modal.Content.Buyer;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Payment.Payment;
import com.athena.Modal.TournamentEntry.TournamentEntry;
import com.athena.Modal.User.Users;
import com.athena.Services.ChannelService;
import com.athena.Services.ContentService;
import com.athena.Services.MongoDBService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.MongoExpression;
import org.springframework.data.mongodb.core.aggregation.AddFieldsOperation;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@RestController
@RequiredArgsConstructor
@RequestMapping("/Unrestricted")
public class UnrestrictedController {
    private final ContentService contentService;
    private final ChannelService channelService;
    private final MongoDBService mongoDBService;

    @GetMapping("/Content")
    public ResponseEntity<PurchasePageResponse> getContent(
            @RequestParam() String contentId,
            @RequestParam() boolean isAuction
    ) {
        Query query = new Query(Criteria.where("_id").is(contentId));
        Content content = mongoDBService.findOne(query, Content.class);

        List<String> ids = content.getBuyers().stream().map(Buyer::getBuyerId).toList();
        Query buyerQuery = new Query(Criteria.where("_id").in(ids));
        Map<String, String> mapping;
        if (isAuction){
            buyerQuery.fields().include("_id").include("username");
            mapping = mongoDBService.find(buyerQuery, Users.class)
                    .stream()
                    .collect(Collectors.toMap(
                            Users::getUserId,
                            Users::getUsername,
                            (existing, _) -> existing
                    ));
        } else {
            buyerQuery.fields().include("_id").include("channelName");
            mapping = mongoDBService.find(buyerQuery, Channel.class)
                    .stream()
                    .collect(Collectors.toMap(
                            Channel::getChannelId,
                            Channel::getChannelName,
                            (existing, _) -> existing
                    ));
        }

        return new ResponseEntity<>(new PurchasePageResponse(content, mapping), HttpStatus.OK);
    }

    @GetMapping("/Tournament/Feed")
    public ResponseEntity<List<TournamentEntry>> getEntries(
            @RequestParam String seed,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        if (seed == null || seed.length() > 50) throw new SivantisException("Seed cannot be null or less than 50");
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        return ResponseEntity.ok(contentService.getSeededEntries(seed, safePage, safeSize));
    }

    @GetMapping("/Feed")
    public ResponseEntity<List<Content>> getFeed(@ModelAttribute FeedData feedData) {
        return new ResponseEntity<>(contentService.getFeed(feedData), HttpStatus.OK);
    }

    @GetMapping("/Channels")
    public ResponseEntity<List<Channel>> getChannels(
            @RequestParam(required = false) String approvedDate,
            @RequestParam(required = false) String createdAt
    )
    {
        return new ResponseEntity<>(channelService.getBrowsedChannels(approvedDate, createdAt), HttpStatus.OK);
    }

    @GetMapping("/Channels/Purchases")
    public ResponseEntity<Map<String, Integer>> getUpcomingChannelPurchases(@RequestParam List<String> channelIds) {
        return new ResponseEntity<>(channelService.getUpcomingChannelPurchases(channelIds), HttpStatus.OK);
    }

    @GetMapping("/Channel")
    public ResponseEntity<Channel> getChannel(@RequestParam() String channelName) {
        Query query = new Query(Criteria.where("channelName").is(channelName));
        return new ResponseEntity<>(mongoDBService.findOne(query, Channel.class), HttpStatus.OK);
    }

    @GetMapping("/Purchased")
    public ResponseEntity<List<PaymentWithContent>> getPurchased(
            @RequestParam(required = false) String paymentDate,
            @RequestParam() String channelName
    ) {
        if (channelName != null && channelName.isEmpty()) {
            throw new SivantisException("Channel name is empty");
        }

        Query query = Query.query(Criteria.where("channelName").is(channelName));
        query.fields().include("_id");
        Channel channel = mongoDBService.findOptional(query, Channel.class).orElseThrow(() -> new SivantisException("Channel not found"));
        String buyerId = channel.getChannelId();
        Criteria matchCriteria = Criteria.where("buyerId").is(buyerId);

        if (paymentDate != null && !paymentDate.isBlank()) {
            Instant parsedActiveDate = Instant.parse(paymentDate);
            matchCriteria.and("paymentDate").lt(parsedActiveDate);
        }

        AddFieldsOperation convertContentIdStage = AddFieldsOperation.builder()
                .addField("contentObjectId")
                .withValue(MongoExpression.create("{$toObjectId: '$contentId'}"))
                .build();

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(matchCriteria),
                Aggregation.sort(Sort.Direction.DESC, "paymentDate"),
                Aggregation.limit(50),
                convertContentIdStage,
                Aggregation.lookup(
                        "content",
                        "contentObjectId",
                        "_id",
                        "contentData"
                ),

                Aggregation.unwind("contentData", true)
        );

        AggregationResults<PaymentWithContent> results = mongoDBService.aggregate(
                aggregation,
                Payment.class,
                PaymentWithContent.class
        );

        List<PaymentWithContent> finalResult = results.getMappedResults();

        if (finalResult.isEmpty()) {
            return ResponseEntity.ok().build();
        }

        return new ResponseEntity<>(finalResult, HttpStatus.OK);
    }

}
