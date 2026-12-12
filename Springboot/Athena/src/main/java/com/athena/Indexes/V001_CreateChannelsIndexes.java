package com.athena.Indexes;


import com.athena.Modal.Channel.Channel;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "001_create_channels_indexes", order = "001", author = "noir")
public class V001_CreateChannelsIndexes {

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(Channel.class);

        // 1. Unique index on channelName
        indexOps.createIndex(
                new Index()
                        .on("channelName", Sort.Direction.ASC)
                        .unique()
                        .sparse()
                        .named("idx_channel_name_unique")
        );

        indexOps.createIndex(
                new Index()
                        .on("scheduledChannelName", Sort.Direction.ASC)
                        .unique()
                        .sparse()
                        .named("idx_scheduled_channel_name_unique")
        );

        // 2. Index on channelStatus
        indexOps.createIndex(
                new Index()
                        .on("channelStatus", Sort.Direction.ASC)
                        .named("channelStatus_index")
        );

        indexOps.createIndex(
                new Index()
                        .on("ownerID", Sort.Direction.ASC)
                        .named("ownerID_index")
        );

        // 3. Index on awvIsUpdated
        indexOps.createIndex(
                new Index()
                        .on("awvIsUpdated", Sort.Direction.ASC)
                        .named("awvIsUpdated_index")
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(Channel.class);
        indexOps.dropIndex("idx_channel_name_unique");
        indexOps.dropIndex("idx_scheduled_channel_name_unique");
        indexOps.dropIndex("ownerID_index");
        indexOps.dropIndex("channelStatus_index");
        indexOps.dropIndex("awvIsUpdated_index");
    }
}