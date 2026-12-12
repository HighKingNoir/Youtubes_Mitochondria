package com.athena.Indexes;

import com.athena.Modal.Content.Content;
import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.CompoundIndexDefinition;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;
import org.bson.Document;

@ChangeUnit(id = "002_create_content_indexes", order = "002", author = "noir")
public class V002_CreateContentIndexes {

    @Execution
    public void execute(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(Content.class);

        // 1. Unique sparse index on youtubeMainVideoID
        indexOps.createIndex(
                new Index()
                        .on("youtubeMainVideoID", Sort.Direction.ASC)
                        .unique()
                        .sparse()
                        .named("idx_youtube_main_video_id_unique")
        );

        // 2. Index on creatorID
        indexOps.createIndex(
                new Index()
                        .on("creatorID", Sort.Direction.ASC)
                        .named("creatorID_index")
        );

        // 3. Compound Index: idx_privacy_active_only (with partialFilter)
        Document keysPrivacy = new Document("contentEnum", 1).append("lastPrivacyCheck", 1);
        Document partialFilter = new Document("isComplete", true);

        indexOps.createIndex(
                new CompoundIndexDefinition(keysPrivacy)
                        .named("idx_privacy_active_only")
                        .partial(PartialIndexFilter.of(partialFilter))
        );

        // 4. Compound Index: idx_daily_check
        Document keysDaily = new Document("contentEnum", 1)
                .append("lastDailyCheckAt", 1)
                .append("dailyCheckupStatus", 1)
                .append("releaseDate", 1);

        indexOps.createIndex(
                new CompoundIndexDefinition(keysDaily)
                        .named("idx_daily_check")
        );
    }

    @RollbackExecution
    public void rollback(MongoTemplate mongoTemplate) {
        var indexOps = mongoTemplate.indexOps(Content.class);
        indexOps.dropIndex("idx_youtube_main_video_id_unique");
        indexOps.dropIndex("creatorID_index");
        indexOps.dropIndex("idx_privacy_active_only");
        indexOps.dropIndex("idx_daily_check");
    }
}
