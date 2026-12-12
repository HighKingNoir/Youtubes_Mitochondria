package com.athena.Indexes;

import com.athena.Modal.Transactions.WatchNowPayLaterTransaction;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "017_create_watch_now_pay_later_channel_id_index", order = "017", author = "noir")
public class V017_CreateWatchNowPayLaterChannelIdIndex {

    private static final String CHANNEL_ID_INDEX = "wnpl_contract_function_details_channel_id_idx";

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(WatchNowPayLaterTransaction.class);
        indexOps.createIndex(
                new Index()
                        .on("contractFunctionDetails.channelId", Sort.Direction.ASC)
                        .named(CHANNEL_ID_INDEX)
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(WatchNowPayLaterTransaction.class);
        indexOps.dropIndex(CHANNEL_ID_INDEX);
    }
}