package com.athena.Indexes;


import com.athena.Modal.WatchNowPayLater.WatchNowPayLater;
import io.mongock.api.annotations.ChangeUnit;

import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "011_create_watch_now_pay_later_indexes", order = "011", author = "noir")
public class V011_CreateWatchNowPayLaterIndexes {

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(WatchNowPayLater.class);

        // 1. Index on channelId
        indexOps.createIndex(
                new Index()
                        .on("channelId", Sort.Direction.ASC)
                        .named("channelId_index")
        );

        indexOps.createIndex(
                new Index()
                        .on("channelId", Sort.Direction.ASC)
                        .on("contentID", Sort.Direction.ASC)
                        .named("channelId_contentID_index")
        );

        indexOps.createIndex(
                new Index()
                        .on("nextPaymentDate", Sort.Direction.DESC)
                        .named("nextPaymentDate_index")
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(WatchNowPayLater.class);
        indexOps.dropIndex("channelId_index");
        indexOps.dropIndex("nextPaymentDate_index");
        indexOps.dropIndex("channelId_contentID_index");
    }
}