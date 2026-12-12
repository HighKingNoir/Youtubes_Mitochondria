package com.athena.DTO;


import com.athena.Modal.Channel.StreamerInfo;


import java.util.ArrayList;


public record ResubmitChannelRequest(
        String channelName,
        ArrayList<StreamerInfo> steamerInfo
) {

}
