package com.athena.Controller;

import com.athena.DTO.PaymentWithContent;
import com.athena.Exception.SivantisException;
import com.athena.Modal.Channel.Channel;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Content.ContentEnum;
import com.athena.Modal.Payment.Payment;
import com.athena.Modal.Payment.PaymentEnum;
import com.athena.Services.ChannelService;
import com.athena.Services.JwtService;
import com.athena.Services.MongoDBService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.MongoExpression;
import org.springframework.data.mongodb.core.aggregation.AddFieldsOperation;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/Payment")
public class PaymentController {
    private final JwtService jwtService;
    private final MongoDBService mongoDBService;
    private final ChannelService channelService;

    @GetMapping("/Purchased")
    public ResponseEntity<List<PaymentWithContent>> getPurchased(
            @RequestParam(required = false) String paymentDate,
            @RequestHeader("Authorization") String jwt
    ) {
        String buyerId = jwtService.extractUserId(jwt);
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

    @DeleteMapping("/Delete/Bid/{contentID}")
    public ResponseEntity<String> deleteBid(@RequestHeader("Authorization") String jwt, @PathVariable String contentID){
        Query contentQuery = new Query(Criteria.where("_id").is(contentID));
        contentQuery.fields().include("_id").include("contentEnum");
        var content = mongoDBService.findOptional(contentQuery, Content.class).orElseThrow(
                () -> new SivantisException("Content Not Found")
        );
        if(!content.getContentEnum().equals(ContentEnum.Inactive)){
            throw new SivantisException("Content must be Inactive to delete");
        }

        Query paymentQuery = new Query(Criteria.where("contentId").is(contentID)
                .and("buyerId").is(jwtService.extractUserId(jwt)));
        paymentQuery.fields().include("_id").include("status");
        var payment = mongoDBService.findOptional(paymentQuery, Payment.class).orElseThrow(
                () -> new SivantisException("Payment Not Found")
        );
        if(!payment.getStatus().equals(PaymentEnum.RefundedPurchase)){
            throw new SivantisException("Must be refunded to delete");
        }
        mongoDBService.remove(paymentQuery, Payment.class);
        return new ResponseEntity<>("Successfully Deleted", HttpStatus.OK);
    }

    @DeleteMapping("/Delete/Purchase/{contentID}/{channelId}")
    public ResponseEntity<String> deletePurchase(@RequestHeader("Authorization") String jwt, @PathVariable String contentID, @PathVariable String channelId){
        channelService.deleteChannelPurchasedVideo(contentID, channelId, jwt);
        return new ResponseEntity<>("Successfully Deleted", HttpStatus.OK);
    }
}
