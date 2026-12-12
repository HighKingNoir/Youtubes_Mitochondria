package com.athena.Services;


import com.athena.Modal.NonceRecord;
import org.springframework.core.env.Environment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.methods.response.EthGetTransactionCount;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class NonceService {
    private final Environment environment;
    private final Web3JService web3JService;
    private final MongoDBService mongoDBService;

    private static final int MAX_DRIFT = 5;

    public BigInteger getNextNonce(String address) {
        String activeProfile = environment.getProperty("spring.profiles.active");
        address = address.toLowerCase();

        Query query = new Query(Criteria.where("_id").is(address));
        Update update = new Update()
                .inc("nonce", 1)
                .set("updatedAt", Instant.now());


        NonceRecord updated = mongoDBService.findModifyAndReturnNew(query, update, NonceRecord.class);

        if (updated == null || updated.getNonce() == null) {
            if ("prod".equalsIgnoreCase(activeProfile)) {
                log.warn("Nonce record missing for {}, falling back to on-chain nonce", address);
            }
            try {
                resetNonceFromChain(address);
            }catch (RuntimeException e){
                return null;
            }
            // Try again after reset
            updated = mongoDBService.findModifyAndReturnNew(query, update, NonceRecord.class);
            if (updated == null || updated.getNonce() == null) {
                return null; // or throw exception, or return BigInteger.ZERO as a last resort
            }
        }

        // Return the nonce *before* the increment
        return  BigInteger.valueOf(updated.getNonce()).subtract(BigInteger.ONE);
    }

    /**
     * Syncs Mongo nonce with on-chain nonce if reset is needed.
     */
    public void resetNonceFromChain(String address) {
        String activeProfile = environment.getProperty("spring.profiles.active");
        address = address.toLowerCase();
        try {
            EthGetTransactionCount response = web3JService.web3j.ethGetTransactionCount(
                    address, DefaultBlockParameterName.PENDING).send();

            BigInteger pendingChainNonce = response.getTransactionCount();

            Query query = new Query(Criteria.where("_id").is(address));
            NonceRecord current = mongoDBService.findOne(query, NonceRecord.class);

            if (current != null) {
                BigInteger localNonce = BigInteger.valueOf(current.getNonce());
                if (localNonce.subtract(pendingChainNonce).compareTo(BigInteger.valueOf(MAX_DRIFT)) <= 0) {
                    // Safe to update: chain nonce is not too far behind local
                    Update update = new Update()
                            .set("nonce", pendingChainNonce.longValue())
                            .set("updatedAt", Instant.now());

                    mongoDBService.upsert(query, update, NonceRecord.class);
                    log.info("Reset nonce for {} to {} (within drift)", address, pendingChainNonce);
                } else {
                    log.warn("Skipping nonce reset for {}: chain nonce {} is behind local {} beyond max drift {}",
                            address, pendingChainNonce, localNonce, MAX_DRIFT);
                }
            } else {
                // No record exists yet — safe to initialize
                Update update = new Update()
                        .set("nonce", pendingChainNonce.longValue())
                        .set("updatedAt", Instant.now());

                mongoDBService.upsert(query, update, NonceRecord.class);
                if ("prod".equalsIgnoreCase(activeProfile)) {
                    log.info("Initialized nonce for {} to {}", address, pendingChainNonce);
                }
            }

        } catch (IOException e) {
            log.error("Failed to reset nonce from chain for address {}", address, e);
            throw new RuntimeException("Failed to reset nonce from chain", e);
        }
    }
}
