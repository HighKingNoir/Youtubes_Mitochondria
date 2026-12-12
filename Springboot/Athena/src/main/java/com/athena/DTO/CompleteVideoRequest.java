package com.athena.DTO;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


public record CompleteVideoRequest(
         String contentID,
         String privacyStatus,
         String duration,
         String youtubeMainVideoID
) {
    
}
