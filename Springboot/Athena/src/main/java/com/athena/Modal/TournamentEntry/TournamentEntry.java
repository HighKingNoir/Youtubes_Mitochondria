package com.athena.Modal.TournamentEntry;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document()
public class TournamentEntry {
    @Id
    private String tournamentEntryId;
    private String userId;
    private String type;
    private String name;
    private Integer likes;
    private Instant createdAt;
    private String youtubeLogo;
}
