package com.athena.Modal.Content;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ContentReport {
    private String reporterId;
    private String report;
    private Instant timeStamp;
}
