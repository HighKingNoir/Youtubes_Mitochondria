package com.athena.Indexes;


import com.athena.Modal.Message.Message;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "012_create_messages_compound_index", order = "012", author = "noir")
public class V012_CreateMessagesCompoundIndex {

    private static final String INDEX_NAME = "user_hasRead_creationDate_idx";

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(Message.class);

        indexOps.createIndex(
                new Index()
                        .on("userId", Sort.Direction.ASC)
                        .on("hasRead", Sort.Direction.ASC)
                        .on("creationDate", Sort.Direction.DESC)
                        .named(INDEX_NAME)
        );

    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(Message.class);
        indexOps.dropIndex(INDEX_NAME);
    }
}
