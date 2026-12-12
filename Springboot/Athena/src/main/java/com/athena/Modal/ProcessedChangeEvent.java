package com.athena.Modal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.BsonDocument;
import org.bson.BsonString;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Document()
@NoArgsConstructor
@AllArgsConstructor
public class ProcessedChangeEvent {
    @Id
    private String id;

    @Indexed(unique = true)
    private BsonDocument resumeToken;

    @Indexed(expireAfter = "30m")
    private Instant createdAt;

    public static ProcessedChangeEvent fromResumeToken(BsonDocument token) {
        return new ProcessedChangeEvent(
                ObjectId.get().toHexString(),
                token,
                Instant.now()
        );
    }

    public static ProcessedChangeEvent fromEventId(String eventId) {
        BsonDocument token = new BsonDocument("eventId", new BsonString(eventId));
        return new ProcessedChangeEvent(
                ObjectId.get().toHexString(),
                token,
                Instant.now()
        );
    }
}
