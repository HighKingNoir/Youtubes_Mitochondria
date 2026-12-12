package com.athena.Indexes;

import com.athena.Modal.Transactions.PayForContentTransaction;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "016_create_pay_for_content_channel_id_index", order = "016", author = "noir")
public class V016_CreatePayForContentChannelIdIndex {

    private static final String CHANNEL_ID_INDEX = "contract_function_details_channel_id_idx";

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(PayForContentTransaction.class);
        indexOps.createIndex(
                new Index()
                        .on("contractFunctionDetails.channelId", Sort.Direction.ASC)
                        .named(CHANNEL_ID_INDEX)
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(PayForContentTransaction.class);
        indexOps.dropIndex(CHANNEL_ID_INDEX);
    }
}
