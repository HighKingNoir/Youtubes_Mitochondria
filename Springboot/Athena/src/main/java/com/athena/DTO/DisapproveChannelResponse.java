package com.athena.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


public record DisapproveChannelResponse(
        String channelID,
        String reason
) {

}
