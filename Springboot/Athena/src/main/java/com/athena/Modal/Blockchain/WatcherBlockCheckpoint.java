package com.athena.Modal.Blockchain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document
@AllArgsConstructor
@NoArgsConstructor
public class WatcherBlockCheckpoint {
    @Id
    private String leaseType;
    private Long lastProcessedBlock;
}
