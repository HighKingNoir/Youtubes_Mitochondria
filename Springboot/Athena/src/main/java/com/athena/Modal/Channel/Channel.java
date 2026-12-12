package com.athena.Modal.Channel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;

@Data
@Builder
@Document
@AllArgsConstructor
@NoArgsConstructor
public class Channel {

    @Id
    //The ID of the content
    private String channelId;

    @Indexed(name = "ownerID_index")
    private String ownerId;

    //The name the user decides to call their channel
    @Indexed(unique = true)
    private String channelName;

    @Indexed(unique = true, sparse = true)
    private String scheduledChannelName;

    private String channelLogo;

    private String channelBanner;

    private String channelDescription;

    private ArrayList<StreamerInfo> streamerInfo;

    @Indexed(name = "channelStatus_index")
    private ChannelStatus channelStatus;

    @Indexed(name = "awvIsUpdated_index")
    private Boolean awvIsUpdated;

    private Instant approvedDate;

    private Boolean isBanned;

    private LocalDate unbanDate;

    private Instant nextAvailableResubmitDate;

    private Instant nextAvailableChangeChannelNameDate;

    private Instant createdAt;

}
