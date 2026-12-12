package com.athena.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


public record WatchNowPayLaterRequest(
        String channelId,
        String contentId,
        Integer paymentIncrements
) {

}
