package com.athena.Indexes;


import com.athena.Modal.Lease.InstanceLeaseCounter;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

import java.time.Duration;

@ChangeUnit(id = "005_create_instance_lease_counter_indexes", order = "005", author = "noir")
public class V005_CreateInstanceLeaseCounterIndexes {

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(InstanceLeaseCounter.class);

        // 1. TTL Index on lastHeartbeat (expires document after 30 seconds)
        indexOps.createIndex(
                new Index()
                        .on("lastHeartbeat", Sort.Direction.ASC)
                        .expire(Duration.ofSeconds(30))
                        .named("heartbeat_index")
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(InstanceLeaseCounter.class);
        indexOps.dropIndex("heartbeat_index");
    }
}
