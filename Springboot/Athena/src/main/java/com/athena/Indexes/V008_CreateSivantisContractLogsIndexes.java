package com.athena.Indexes;


import com.athena.Modal.Blockchain.SivantisContractLogs;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "008_create_sivantis_contract_logs_indexes", order = "008", author = "noir")
public class V008_CreateSivantisContractLogsIndexes {

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(SivantisContractLogs.class);

        // 1. Single-field Ascending Index on creationDate
        indexOps.createIndex(
                new Index()
                        .on("creationDate", Sort.Direction.DESC)
                        .named("creationDate_index")
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(SivantisContractLogs.class);
        indexOps.dropIndex("creationDate_index");
    }
}
