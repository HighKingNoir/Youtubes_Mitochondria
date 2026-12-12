package com.athena.Indexes;


import com.athena.Modal.Blockchain.ClientSideMultiCallPackage;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "003_create_client_side_multi_call_package_indexes", order = "003", author = "noir")
public class V003_CreateClientSideMultiCallPackageIndexes {

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(ClientSideMultiCallPackage.class);

        // 1. Index on creationDate
        indexOps.createIndex(
                new Index()
                        .on("creationDate", Sort.Direction.ASC)
                        .named("creation_date_index")
        );

        // 2. Index on status
        indexOps.createIndex(
                new Index()
                        .on("status", Sort.Direction.ASC)
                        .named("status_index")
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(ClientSideMultiCallPackage.class);
        indexOps.dropIndex("creation_date_index");
        indexOps.dropIndex("status_index");
    }
}
