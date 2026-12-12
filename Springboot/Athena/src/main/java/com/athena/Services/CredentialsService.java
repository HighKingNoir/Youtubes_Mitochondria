package com.athena.Services;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.web3j.crypto.Credentials;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

@Service
@Slf4j
public class CredentialsService {

    private final List<Credentials> pool;
    private final AtomicInteger counter = new AtomicInteger();

    public CredentialsService(Environment env) {
        this.pool = Stream.of("one", "two", "three", "four", "five", "six")
                .map(n -> env.getRequiredProperty("private.key." + n))
                .map(Credentials::create)
                .toList(); // immutable
        log.info("Initialized CredentialsService with {} wallets", pool.size());
    }

    public Credentials getCredentials() {
        return pool.get(Math.floorMod(counter.getAndIncrement(), pool.size()));
    }
}
