package com.athena.Modal.Channel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document
@CompoundIndex(name = "user_channel_idx", def = "{'userId': 1, 'channelId': 1}", unique = true)
public class Subscription {

    @Id
    private String id;

    @Indexed
    private String userId;

    @Indexed
    private String channelId;

    private Instant subscribedAt;
}
