package com.athena.Modal.Message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document
@CompoundIndex(name = "user_hasRead_creationDate_idx", def = "{'userId': 1, 'hasRead': 1, 'creationDate': -1}")
public class Message {

    @Id
    //The message ID
    private String messageId;
    private String userId;

    private String contentId;

    private String channelId;

    //the contents of the message
    private String transactionHash;

    //the contents of the message
    private ArrayList<String> extraInfo;

    //If the user has viewed the message
    private Boolean hasRead;

    //Weather the content is a Welcome, Announcement, Payment, Refund, YoutubeEmails message, etc...
    private MessageEnum messageEnum;

    private Instant creationDate;
}
