package com.athena.Indexes;


import com.athena.Modal.Channel.Subscription;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "014_create_subscription_indexes", order = "014", author = "noir")
public class V014_CreateSubscriptionIndexes {

    private static final String USER_CHANNEL_COMPOUND_INDEX = "user_channel_unique_idx";
    private static final String CHANNEL_INDEX = "channelId_index";

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(Subscription.class);

        // 1. Unique Compound Index (userId ASC -> channelId ASC)
        // Ensures a user can only subscribe to a channel once and speeds up check queries
        indexOps.createIndex(
                new Index()
                        .on("userId", Sort.Direction.ASC)
                        .on("channelId", Sort.Direction.ASC)
                        .named(USER_CHANNEL_COMPOUND_INDEX)
                        .unique()
        );

        // 2. Single-field Index on channelId
        // Allows fast queries to retrieve all subscribers for a given channel
        indexOps.createIndex(
                new Index()
                        .on("channelId", Sort.Direction.ASC)
                        .named(CHANNEL_INDEX)
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(Subscription.class);

        indexOps.dropIndex(USER_CHANNEL_COMPOUND_INDEX);
        indexOps.dropIndex(CHANNEL_INDEX);
    }
}