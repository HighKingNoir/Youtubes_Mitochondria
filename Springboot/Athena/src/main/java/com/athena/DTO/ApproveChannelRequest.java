package com.athena.DTO;


import com.athena.Modal.Channel.StreamerInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ApproveChannelRequest {
    private String channelId;
    private ArrayList<StreamerInfo> streamerInfo;
}
