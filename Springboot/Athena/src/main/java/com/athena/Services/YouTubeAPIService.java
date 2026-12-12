package com.athena.Services;


import com.athena.Modal.Content.Content;
import com.athena.Modal.Content.ContentEnum;
import com.athena.Modal.Lease.LeaseType;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.youtube.YouTube;
import com.google.api.services.youtube.model.Video;
import com.google.api.services.youtube.model.VideoListResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static com.google.common.collect.Lists.partition;

@Service
@Slf4j
@RequiredArgsConstructor
public class YouTubeAPIService {
    private final MongoTemplate mongoTemplate;
    private final MessageService messageService;
    private final TimedLeaseExecutor timedLeaseExecutor;
    private final ServerSideMultiSendContractService serverSideMultiSendContractService;

    private final Duration MIN_DELAY = Duration.ofMinutes(8);
    private final Duration MAX_DELAY = Duration.ofMinutes(10);
    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();

    @Value("${youtube.api.key:}")
    private String API_KEY;

    private final YouTube youTube = new YouTube.Builder(
            new NetHttpTransport(), JSON_FACTORY, null)
            .setApplicationName("Sivantis")
            .build();

    @EventListener(ApplicationReadyEvent.class)
    public void startWatcher() {
        timedLeaseExecutor.start(
                LeaseType.PrivacyCheck,
                this::videoPrivacyCheck,
                MIN_DELAY,
                MAX_DELAY
        );
    }

    public void videoPrivacyCheck() {
        int limit = 100;
        ArrayList<Content> failedContent = new ArrayList<>();
        while (true) {
            List<Content> batch = claimVideoCheckBatch();
            if (batch.isEmpty()) break;

            List<List<Content>> partitions = partition(batch, 50);
            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                List<Future<List<Content>>> futures = partitions.stream()
                        .map(partition -> executor.submit(() -> processBatch(partition)))
                        .toList();
                for (Future<List<Content>> future : futures) {
                    try {
                        failedContent.addAll(future.get());
                        if (failedContent.size() >= limit) {
                            List<Content> snapshotToProcess = List.copyOf(failedContent);
                            failedContent.clear();
                            Thread.startVirtualThread(() -> {
                                try {
                                    serverSideMultiSendContractService.returnAllManaMultiCall(snapshotToProcess);
                                    messageService.failedVideoMessage(snapshotToProcess, List.of());
                                } catch (Exception e) {
                                    log.error("Blockchain multi-call or messaging failed for batch", e);
                                }
                            });
                        }
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to process partition", e);
                    }
                }
            }
        }

        if (!failedContent.isEmpty()) {
            serverSideMultiSendContractService.returnAllManaMultiCall(failedContent);
            messageService.failedVideoMessage(failedContent, List.of());
        }
    }

    private List<Content> processBatch(List<Content> contentBatch) {
        if (API_KEY.isEmpty()) {
            return null;
        }
        try {
            List<String> youtubeVideoIds = contentBatch.stream()
                    .map(Content::getYoutubeMainVideoID)
                    .filter(Objects::nonNull)
                    .toList();

            YouTube.Videos.List listRequest = youTube.videos().list(List.of("status"))
                    .setKey(API_KEY)
                    .setId(youtubeVideoIds);

            VideoListResponse response = listRequest.execute();

            List<String> allFailedVideosIds = response.getItems().stream()
                    .map(Video::getId)
                    .filter(Objects::nonNull)
                    .toList();

            if (allFailedVideosIds.isEmpty()) {
                return List.of();
            }

            Set<String> failedIdsSet = new HashSet<>(allFailedVideosIds);

            return contentBatch.stream()
                    .filter(content -> failedIdsSet.contains(content.getYoutubeMainVideoID()))
                    .toList();

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private List<Content> claimVideoCheckBatch() {
        int batchSize = 250;
        Instant now = Instant.now();
        Instant threshold = now.minus(Duration.ofMinutes(8));

        Query query = Query.query(
                new Criteria().andOperator(
                        Criteria.where("isComplete").is(true),
                        Criteria.where("contentEnum").in(List.of(ContentEnum.Active, ContentEnum.InProgress)),
                        Criteria.where("lastPrivacyCheck").lt(threshold)
                )
        ).limit(batchSize);
        List<Content> batch = mongoTemplate.find(query, Content.class);

        if (!batch.isEmpty()) {
            mongoTemplate.updateMulti(
                    Query.query(Criteria.where("_id").in(batch.stream().map(Content::getContentId).toList())),
                    new Update().set("lastPrivacyCheck", now),
                    Content.class
            );
        }

        return batch;
    }

}
