package com.athena.Controller;

import com.athena.Exception.SivantisException;
import com.athena.Modal.Channel.Channel;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Message.Message;
import com.athena.Modal.Payment.Payment;
import com.athena.Modal.User.Users;
import com.athena.Services.JwtService;
import com.athena.Services.MessageService;
import com.athena.Services.MongoDBService;
import com.athena.Services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequiredArgsConstructor
@RequestMapping("/Message")
public class MessageController {
    private final JwtService jwtService;
    private final MessageService messageService;
    private final MongoDBService mongoDBService;

    @GetMapping("/Unread")
    public ResponseEntity<List<Message>> getUnreadMessages(@RequestHeader("Authorization") String jwt){
        Query messageQuery = new Query(Criteria.where("userId").is(jwtService.extractUserId(jwt)).and("hasRead").is(false))
                .with(Sort.by(Sort.Direction.DESC, "creationDate"))
                .limit(30);
        List<Message> messages = mongoDBService.find(messageQuery, Message.class);
        return new ResponseEntity<>(messages , HttpStatus.OK);
    }

    @GetMapping("/Unread/Count")
    public ResponseEntity<Long> getUnreadMessagesCount(@RequestHeader("Authorization") String jwt){
        Query messageQuery = new Query(Criteria.where("userId").is(jwtService.extractUserId(jwt)).and("hasRead").is(false));
        return new ResponseEntity<>(mongoDBService.count(messageQuery, Message.class), HttpStatus.OK);
    }

    @GetMapping("/All")
    public ResponseEntity<List<Message>> getAllUserMessages(@RequestHeader("Authorization") String jwt, @RequestParam(required = false) String start){
        Query messageQuery = new Query(Criteria.where("userId").is(jwtService.extractUserId(jwt)));

        if (start != null && !start.isBlank()) {
            Instant parsedCreationDate = Instant.parse(start);
            messageQuery.addCriteria(Criteria.where("creationDate").lt(parsedCreationDate));
        }
        messageQuery.with(Sort.by(Sort.Direction.DESC, "creationDate"))
                .limit(50);

        return ResponseEntity.status(HttpStatus.OK).body(mongoDBService.find(messageQuery, Message.class));
    }

    @GetMapping("/Content")
    public ResponseEntity<Map<String, Content>> getRelatedContent(@RequestParam() ArrayList<String> contentIds){
        if (contentIds == null || contentIds.isEmpty() || contentIds.size() > 50) return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new HashMap<>());

        Query query = new Query(Criteria.where("_id").in(contentIds));
        query.fields().include("_id").include("thumbnail").include("contentName")
                .include("releaseDate").include("youtubeMainVideoID");

        Map<String, Content> contentMap = mongoDBService.find(query, Content.class).stream()
                .collect(Collectors.toMap(
                        Content::getContentId,
                        c -> c,
                        (existing, _) -> existing
                ));

        return ResponseEntity.status(HttpStatus.OK).body(contentMap);
    }


    @GetMapping("/Channel")
    public ResponseEntity<Map<String, Channel>> getRelatedChannels(@RequestParam() ArrayList<String> channelIds){
        if (channelIds == null || channelIds.isEmpty() || channelIds.size() > 50) return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new HashMap<>());

        Query query = new Query(Criteria.where("_id").in(channelIds));
        query.fields().include("_id").include("channelName");

        Map<String, Channel> channelMap = mongoDBService.find(query, Channel.class).stream()
                .collect(Collectors.toMap(
                        Channel::getChannelId,
                        c -> c,
                        (existing, _) -> existing
                ));

        return ResponseEntity.status(HttpStatus.OK).body(channelMap);
    }


    @PatchMapping("/Read/{messageID}")
    public ResponseEntity<Object> markAsRead(@PathVariable String messageID){
        Query messageQuery = new Query(Criteria.where("_id").is(messageID));
        Update update = new Update().set("hasRead", true);
        mongoDBService.updateFirst(messageQuery, update, Message.class);
        return ResponseEntity.status(HttpStatus.OK).build();
    }


}
