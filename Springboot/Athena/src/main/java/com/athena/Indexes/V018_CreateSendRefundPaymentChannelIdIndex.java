package com.athena.Indexes;

import com.athena.Modal.Transactions.SendRefundPaymentTransaction;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "018_create_send_refund_payment_channel_id_index", order = "018", author = "noir")
public class V018_CreateSendRefundPaymentChannelIdIndex {

    private static final String CHANNEL_ID_INDEX = "refund_contract_function_details_channel_id_idx";

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(SendRefundPaymentTransaction.class);
        indexOps.createIndex(
                new Index()
                        .on("contractFunctionDetails.channelId", Sort.Direction.ASC)
                        .named(CHANNEL_ID_INDEX)
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(SendRefundPaymentTransaction.class);
        indexOps.dropIndex(CHANNEL_ID_INDEX);
    }
}