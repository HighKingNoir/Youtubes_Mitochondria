package com.athena.DTO;


import com.athena.Modal.Channel.StreamerInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;

public record ChannelStreamerInfoRecord(
        String channelId,
        ArrayList<StreamerInfo> streamerInfo
) {

}
