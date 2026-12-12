package com.athena.Indexes;

import com.athena.Modal.TournamentEntry.TournamentEntry;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "021_create_tournament_entry_type_likes_index", order = "021", author = "noir")
public class V021_CreateTournamentEntryTypeLikesIndex {

    private static final String TYPE_LIKES_INDEX = "tournament_entry_type_likes_idx";
    private static final String USER_CREATED_AT_INDEX = "tournament_entry_user_created_at_idx";

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(TournamentEntry.class);
        indexOps.createIndex(
                new Index()
                        .on("type", Sort.Direction.ASC)
                        .on("likes", Sort.Direction.DESC)
                        .named(TYPE_LIKES_INDEX)
        );
        indexOps.createIndex(
                new Index()
                        .on("userId", Sort.Direction.ASC)
                        .on("createdAt", Sort.Direction.DESC)
                        .named(USER_CREATED_AT_INDEX)
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(TournamentEntry.class);
        indexOps.dropIndex(TYPE_LIKES_INDEX);
        indexOps.dropIndex(USER_CREATED_AT_INDEX);
    }
}
