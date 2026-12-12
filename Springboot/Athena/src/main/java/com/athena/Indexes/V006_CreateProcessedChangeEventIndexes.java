package com.athena.Indexes;


import com.athena.Modal.ProcessedChangeEvent;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

import java.time.Duration;

@ChangeUnit(id = "006_create_processed_change_event_indexes", order = "006", author = "noir")
public class V006_CreateProcessedChangeEventIndexes {

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(ProcessedChangeEvent.class);

        // 1. Unique sparse index on resumeToken
        indexOps.createIndex(
                new Index()
                        .on("resumeToken", Sort.Direction.ASC)
                        .unique()
                        .sparse()
                        .named("idx_resume_token_unique")
        );

        indexOps.createIndex(
                new Index()
                        .on("createdAt", Sort.Direction.ASC)
                        .expire(Duration.ofMinutes(30))
                        .named("idx_created_at_ttl")
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(ProcessedChangeEvent.class);
        indexOps.dropIndex("idx_resume_token_unique");
        indexOps.dropIndex("idx_created_at_ttl");
    }
}