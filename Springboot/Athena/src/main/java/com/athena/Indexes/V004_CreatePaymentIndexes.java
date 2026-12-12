package com.athena.Indexes;


import com.athena.Modal.Payment.Payment;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "004_create_payment_indexes", order = "004", author = "noir")
public class V004_CreatePaymentIndexes {
    private static final String INDEX_NAME = "buyerId_contentId_idx";

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(Payment.class);

        indexOps.createIndex(
                new Index()
                        .on("buyerId", Sort.Direction.ASC)
                        .on("contentId", Sort.Direction.ASC)
                        .unique()
                        .named(INDEX_NAME)
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(Payment.class);
        indexOps.dropIndex(INDEX_NAME);
    }
}