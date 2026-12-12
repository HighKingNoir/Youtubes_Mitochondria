package com.athena.Indexes;


import com.athena.Modal.User.Users;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "010_create_users_indexes", order = "010", author = "noir")
public class V010_CreateUsersIndexes {

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(Users.class);

        // 1. Unique sparse index on username
        indexOps.createIndex(
                new Index()
                        .on("username", Sort.Direction.ASC)
                        .unique()
                        .sparse()
                        .named("username_index")
        );

        indexOps.createIndex(
                new Index()
                        .on("googleSubject", Sort.Direction.ASC)
                        .unique()
                        .sparse()
                        .named("googleSubject_index")
        );

        // 2. Unique sparse index on email
        indexOps.createIndex(
                new Index()
                        .on("email", Sort.Direction.ASC)
                        .unique()
                        .sparse()
                        .named("idx_email_unique")
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(Users.class);
        indexOps.dropIndex("username_index");
        indexOps.dropIndex("googleSubject_index");
        indexOps.dropIndex("idx_email_unique");
    }
}
