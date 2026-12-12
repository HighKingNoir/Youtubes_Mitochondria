package com.athena.Controller;

import com.athena.DTO.*;
import com.athena.Exception.SivantisException;
import com.athena.Modal.Channel.Channel;
import com.athena.Modal.Channel.StreamerInfo;
import com.athena.Modal.Channel.Subscription;
import com.athena.Services.ChannelService;
import com.athena.Services.JwtService;
import com.athena.Services.MongoDBService;
import com.mongodb.client.model.Variable;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.MongoExpression;
import org.springframework.data.mongodb.core.aggregation.AddFieldsOperation;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationExpression;
import org.springframework.data.mongodb.core.aggregation.LookupOperation;
import org.springframework.data.mongodb.core.query.Collation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/Channel")
public class ChannelController {
    private final JwtService jwtService;
    private final ChannelService channelService;
    private final MongoDBService mongoDBService;

    @PostMapping("/Kick/Token")
    public ResponseEntity<String> exchangeCodeForToken(@RequestBody KickTokenRequest kickTokenRequest) {
        return channelService.exchangeCodeForToken(kickTokenRequest);
    }

    @PostMapping("/NewChannel")
    public ResponseEntity<Channel> requestNewChannel(@RequestBody @Valid ChannelRequest channelRequest, @RequestHeader("Authorization") String jwt) throws IOException {
        return new ResponseEntity<>(channelService.requestChannel(channelRequest, jwt), HttpStatus.CREATED);
    }

    @GetMapping("/User/Channels")
    public ResponseEntity<List<Channel>> getUserChannels(@RequestHeader("Authorization") String jwt){
        Query channelQuery = new Query(Criteria.where("ownerId").is(jwtService.extractUserId(jwt)));
        List<Channel> channels = mongoDBService.find(channelQuery, Channel.class);
        return new ResponseEntity<>(channels , HttpStatus.OK);
    }


    @GetMapping("/User/Channel/{channelName}")
    public ResponseEntity<Channel> getChannelByName(@PathVariable String channelName){
        Query channelQuery = new Query(Criteria.where("channelName").is(channelName));
        Channel channels = mongoDBService.findOne(channelQuery, Channel.class);
        return new ResponseEntity<>(channels , HttpStatus.OK);
    }

    @PutMapping("/Resubmit")
    public ResponseEntity<String> resubmitChannel(@RequestBody ResubmitChannelRequest resubmitChannelRequest, @RequestHeader("Authorization") String jwt) {
        channelService.resubmitChannelRequest(resubmitChannelRequest, jwt);
        return new ResponseEntity<>("Resubmission  Successful" , HttpStatus.OK);
    }

    @GetMapping("/User/Subscriptions")
    public ResponseEntity<List<Channel>> getChannels(
            @RequestHeader("Authorization") String jwt,
            @RequestParam(defaultValue = "0") int page
    )
    {
        String userId = jwtService.extractUserId(jwt);

        AddFieldsOperation convertChannelIdStage = AddFieldsOperation.builder()
                .addField("channelObjectId")
                .withValue(MongoExpression.create("{$toObjectId: '$channelId'}"))
                .build();

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("userId").is(userId)),
                Aggregation.sort(Sort.Direction.DESC, "subscribedAt"),
                skip((long) page * 50),
                limit(50),
                convertChannelIdStage,
                Aggregation.lookup("channel", "channelObjectId", "_id", "channelInfo"),
                Aggregation.unwind("$channelInfo"),
                Aggregation.replaceRoot("$channelInfo")
        );

        List<Channel> channels = mongoDBService.aggregate(aggregation, Subscription.class, Channel.class).getMappedResults();
        return new ResponseEntity<>(channels, HttpStatus.OK);
    }


    @GetMapping("/User/Subscriptions/Min")
    public ResponseEntity<List<Channel>> getUserSubscriptionsMin(
            @RequestHeader("Authorization") String jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        String userId = jwtService.extractUserId(jwt);
        AddFieldsOperation convertChannelIdStage = AddFieldsOperation.builder()
                .addField("channelObjectId")
                .withValue(MongoExpression.create("{$toObjectId: '$channelId'}"))
                .build();

        Aggregation aggregation = newAggregation(
                match(Criteria.where("userId").is(userId)),
                convertChannelIdStage,
                lookup("channel", "channelObjectId", "_id", "channelInfo"),
                sort(Sort.Direction.ASC, "channelInfo.channelName"),
                skip((long) page * size),
                limit(size),
                unwind("$channelInfo"),
                replaceRoot("channelInfo"),
                project()
                        .and("_id").as("channelId")
                        .and("channelName").as("channelName")
                        .and("channelLogo").as("channelLogo")
        );

        List<Channel> channels = mongoDBService.aggregate(aggregation, Subscription.class, Channel.class).getMappedResults();
        return new ResponseEntity<>(channels, HttpStatus.OK);
    }

    @PostMapping("/Batch")
    public ResponseEntity<HashMap<String, String>> batchPurchase(
            @RequestParam() ArrayList<String> contentIds,
            @RequestHeader("Authorization") String jwt
    ) {
        if (contentIds == null || contentIds.isEmpty() || contentIds.size() > 50) return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        return new ResponseEntity<>(channelService.batchPurchase(contentIds, jwt), HttpStatus.OK);
    }

    @GetMapping("/Exist/Channel/{channelName}")
    // @dev Generates a new user entity
    public ResponseEntity<Boolean> channelNameExist(@PathVariable String channelName){
        Query channelNameQuery = new Query(Criteria.where("channelName").is(channelName));
        channelNameQuery.collation(Collation.of("en").strength(Collation.ComparisonLevel.secondary()));
        return new ResponseEntity<>(mongoDBService.exists(channelNameQuery, Channel.class),HttpStatus.OK);
    }

    @GetMapping("/Exist/Channel/{platform}/{streamerId}")
    public ResponseEntity<Boolean> channelExist(
            @PathVariable String platform,
            @PathVariable String streamerId) {

        Query query = new Query(
                Criteria.where("streamerInfo").elemMatch(
                        Criteria.where("platform").is(platform)
                                .and("streamerId").is(streamerId)
                )
        );

        boolean exists = mongoDBService.exists(query, Channel.class);
        return ResponseEntity.ok(exists);
    }

    @PutMapping("/Remove")
    public ResponseEntity<String> removeStreamerInfo(@RequestParam(name = "channelName") String channelName, @RequestParam(name = "indexToRemove") int indexToRemove, @RequestHeader("Authorization") String jwt){
        channelService.removeStreamerInfo(channelName, indexToRemove, jwt);
        return new ResponseEntity<>("Streamer Info Removed", HttpStatus.OK);
    }

    @PutMapping("/Add")
    public ResponseEntity<String> addStreamerInfo(@RequestParam(name = "channelName") String channelName, @RequestBody StreamerInfo streamerInfo, @RequestHeader("Authorization") String jwt){
        channelService.addStreamerInfo(channelName, streamerInfo, jwtService.getToken(jwt));
        return new ResponseEntity<>("Streamer Info Added", HttpStatus.OK);
    }

    @PutMapping("/ChangeName")
    public ResponseEntity<String> changeChannelName(@RequestBody @Valid ChangeChannelNameRequest changeChannelNameRequest, @RequestHeader("Authorization") String jwt){
        channelService.changeChannelName(changeChannelNameRequest, jwt);
        return new ResponseEntity<>("Channel Name Changed", HttpStatus.OK);
    }

    @PostMapping("/Pay")
    public ResponseEntity<Double> payForContent(@RequestBody ChannelPaymentRequest channelPaymentRequest, @RequestHeader("Authorization") String jwt) {
        return new ResponseEntity<>(channelService.payForContent(channelPaymentRequest, jwt), HttpStatus.OK);
    }

    @PostMapping("/WatchNowPayLater")
    public ResponseEntity<Double> watchNowPayLater(@RequestBody WatchNowPayLaterRequest watchNowPayLaterRequest, @RequestHeader("Authorization") String jwt) {
        return new ResponseEntity<>(channelService.watchNowPayLater(watchNowPayLaterRequest, jwt), HttpStatus.OK);
    }

    @PostMapping("/Refund")
    public ResponseEntity<String> refundContent(@RequestBody ChannelPaymentRequest channelRefundPaymentRequest, @RequestHeader("Authorization") String jwt) {
        channelService.refundPayment(channelRefundPaymentRequest, jwt);
        return new ResponseEntity<>("Refund Successful", HttpStatus.OK);
    }

    @GetMapping("/Pending/Mana/{channelId}")
    public ResponseEntity<Double> getChannelPendingManaAmount(@PathVariable String channelId){
        return new ResponseEntity<>(channelService.pendingChannelPurchasesManaAmount(channelId), HttpStatus.OK);
    }

    @PostMapping("/Subscribe")
    public ResponseEntity<String> subscribe(@RequestParam String channelId, @RequestHeader("Authorization") String jwt){
        channelService.subscribeToChannel(channelId, jwt);
        return new ResponseEntity<>("Subscribed", HttpStatus.OK);
    }

    @DeleteMapping("/Unsubscribe/{channelId}")
    public ResponseEntity<String> unsubscribe(@PathVariable String channelId, @RequestHeader("Authorization") String jwt){
        channelService.unsubscribeFromChannel(channelId, jwt);
        return new ResponseEntity<>("Unsubscribed", HttpStatus.OK);
    }

    @GetMapping("/Subscription/Exist")
    public ResponseEntity<Boolean> subscriptionExist(@RequestParam String channelId, @RequestHeader("Authorization") String jwt){
        Query query = new Query(Criteria.where("channelId").is(channelId).and("userId").is(jwtService.extractUserId(jwt)));
        return new ResponseEntity<>(mongoDBService.exists(query, Subscription.class), HttpStatus.OK);
    }

    @PutMapping("/Edit")
    public ResponseEntity<Channel> editChannel(@RequestBody EditChannelRequest editChannelRequest, @RequestHeader("Authorization") String jwt){
        return new ResponseEntity<>(channelService.editChannel(editChannelRequest, jwt), HttpStatus.OK);
    }
}
