package com.athena.Indexes;

import com.athena.Modal.PayLater;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "015_create_pay_later_indexes", order = "015", author = "noir")
public class V015_CreatePayLaterIndexes {
    private static final String USER_CONTENT_COMPOUND_INDEX = "user_content_unique_idx";

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(PayLater.class);
        indexOps.createIndex(
                new Index()
                        .on("userId", Sort.Direction.ASC)
                        .on("contentId", Sort.Direction.ASC)
                        .named(USER_CONTENT_COMPOUND_INDEX)
                        .unique()
        );

    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(PayLater.class);

        indexOps.dropIndex(USER_CONTENT_COMPOUND_INDEX);

    }
}
