package com.athena.Modal.Lease;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.IndexDirection;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Builder
@Document
@NoArgsConstructor
@AllArgsConstructor
public class InstanceLeaseCounter {
    @Id
    private String instanceId;
    private int leaseCount;

    @Indexed(name = "heartbeat_index", direction = IndexDirection.ASCENDING, expireAfter = "30s")
    private Instant lastHeartbeat;
}

