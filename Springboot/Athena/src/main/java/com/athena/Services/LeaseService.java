package com.athena.Services;


import com.athena.Modal.Lease.InstanceLeaseCounter;
import com.athena.Modal.Lease.Lease;
import com.athena.Modal.Lease.LeaseType;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LeaseService {

    private final MongoTemplate mongoTemplate;
    public final String instanceId = UUID.randomUUID().toString();
    private static final long LEASE_DURATION_MS = 40_000L;

    @PreDestroy
    public void shutdown() {
        var query = Query.query(Criteria.where("ownerId").is(instanceId));
        mongoTemplate.remove(query, Lease.class);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initHeartbeat() {
        log.info("Registering cluster instance footprint: {}", instanceId);
        heartbeat();
    }

    public boolean tryAcquire(LeaseType leaseType) {
        var query = new Query().with(Sort.by(Sort.Direction.ASC, "leaseCount")).limit(1);
        var lowest = mongoTemplate.findOne(query, InstanceLeaseCounter.class);

        if (lowest != null && !lowest.getInstanceId().equals(instanceId)) {
            return false;
        }

        if (acquireLock(leaseType)) {
            incrementLeaseCount(1);
            return true;
        }

        return false;
    }

    public boolean renew(LeaseType leaseType) {
        var query = Query.query(Criteria.where("_id").is(leaseType.name()).and("ownerId").is(instanceId));
        Instant newExpiry = Instant.now().plusMillis(LEASE_DURATION_MS);
        var update = new Update().set("expiresAt", newExpiry);
        var result = mongoTemplate.updateFirst(query, update, Lease.class);
        return result.getModifiedCount() == 1;
    }

    public void release(LeaseType leaseType) {
        var query = Query.query(Criteria.where("_id").is(leaseType.name()).and("ownerId").is(instanceId));
        var result = mongoTemplate.remove(query, Lease.class);
        if (result.getDeletedCount() > 0) {
            incrementLeaseCount(-1);
        }
    }

    @Scheduled(fixedRate = 10_000)
    public void heartbeat() {
        var update = new Update()
                .currentDate("lastHeartbeat")
                .setOnInsert("leaseCount", 0);

        mongoTemplate.upsert(
                Query.query(Criteria.where("_id").is(instanceId)),
                update,
                InstanceLeaseCounter.class
        );
    }

    private void incrementLeaseCount(int amount) {
        mongoTemplate.updateFirst(
                Query.query(Criteria.where("_id").is(instanceId)),
                new Update().inc("leaseCount", amount),
                InstanceLeaseCounter.class
        );
    }

    private boolean acquireLock(LeaseType leaseType) {
        Instant newExpiry = Instant.now().plusMillis(LEASE_DURATION_MS);
        var query = Query.query(
                Criteria.where("_id").is(leaseType.name()).andOperator(
                        new Criteria().orOperator(
                                Criteria.where("ownerId").is(instanceId),
                                Criteria.where("expiresAt").lte(Instant.now())
                        )
                )
        );

        var update = new Update()
                .set("ownerId", instanceId)
                .set("expiresAt", newExpiry);

        var result = mongoTemplate.updateFirst(query, update, Lease.class);
        if (result.getModifiedCount() > 0) {
            return true;
        }

        try {
            Lease newLease = Lease.builder()
                    .leaseType(leaseType.name())
                    .ownerId(instanceId)
                    .expiresAt(newExpiry)
                    .build();
            mongoTemplate.insert(newLease);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        } catch (Exception e) {
            log.error("Unexpected error acquiring lock for {}", leaseType, e);
            return false;
        }
    }
}
