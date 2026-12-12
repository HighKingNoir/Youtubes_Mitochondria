package com.athena.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


public record SentVideoRequest(
        String contentID,
        String messageID
) {

}
