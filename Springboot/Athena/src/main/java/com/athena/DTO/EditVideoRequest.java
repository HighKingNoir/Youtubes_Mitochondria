package com.athena.DTO;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


public record EditVideoRequest(
         String contentID,
         String contentName,
         String description,
         String youtubeTrailerVideoID
) {
    
}
