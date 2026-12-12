package com.athena.Indexes;

import com.athena.Modal.TournamentEntry.TournamentEntryLike;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "020_create_tournament_entry_like_entry_user_unique_index", order = "020", author = "noir")
public class V020_CreateTournamentEntryLikeEntryUserUniqueIndex {

    private static final String ENTRY_USER_UNIQUE_INDEX = "entry_user_unique_idx";

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(TournamentEntryLike.class);
        indexOps.createIndex(
                new Index()
                        .on("userId", Sort.Direction.ASC)
                        .on("tournamentEntryId", Sort.Direction.ASC)
                        .named(ENTRY_USER_UNIQUE_INDEX)
                        .unique()
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(TournamentEntryLike.class);
        indexOps.dropIndex(ENTRY_USER_UNIQUE_INDEX);
    }
}
