package com.mda.lesson.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.mda.lesson.client.KeycloakWebclientTokenClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@RequiredArgsConstructor
@Slf4j
public class TechTokenServiceWebClientImpl {

    private final KeycloakWebclientTokenClient tokenClient;
    private static final long SAFETY_MARGIN_SEC = 60;

    private final Cache<String, Mono<TokenHolder>> cache = Caffeine.newBuilder()
            .maximumSize(100)
            .expireAfterWrite(15, TimeUnit.MINUTES)
            .build();

    public Mono<String> getToken(String clientAlias) {
        return cache.get(clientAlias, this::loadTokenMono)
                .map(TokenHolder::getAccessToken);
    }

    private Mono<TokenHolder> loadTokenMono(String clientAlias) {
        return tokenClient.getToken(clientAlias)
                .map(response -> {
                    if (response.expiresIn() == null) {
                        throw new IllegalStateException("expiresIn is null for " + clientAlias);
                    }
                    long ttlMillis = (response.expiresIn() - SAFETY_MARGIN_SEC) * 1000L;
                    return new TokenHolder(response.accessToken(), ttlMillis);
                })
                .retryWhen(Retry.backoff(3, Duration.ofMillis(200)))
                .doOnError(e -> {
                    log.error("Failed to load token for client={}: {}", clientAlias, e.getMessage());
                    cache.invalidate(clientAlias);  // подчищаем кэш на всякий случай
                });
    }
}