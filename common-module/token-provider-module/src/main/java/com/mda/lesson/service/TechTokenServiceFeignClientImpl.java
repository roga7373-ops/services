package com.mda.lesson.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.mda.lesson.client.FeignTokenClient;
import com.mda.lesson.config.TokenProperties;
import com.mda.lesson.dto.TechTokenRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;

@RequiredArgsConstructor
@Slf4j
public class TechTokenServiceFeignClientImpl {

    private final FeignTokenClient feignClient;
    private final TokenProperties properties;

    private static final long SAFETY_MARGIN_SEC = 60;

    /**
     * Кэш: clientAlias -> Mono<TokenHolder>
     * Важно: храним именно Mono + cache() внутри
     */
    private final Cache<String, TokenHolder> cache = Caffeine.newBuilder()
            .maximumSize(100)
            .expireAfterWrite(15, TimeUnit.MINUTES) // fallback TTL
            .build();

    public String getToken(String clientAlias) {
        return cache.get(clientAlias, this::loadTokenMono).getAccessToken();
    }

    private TokenHolder loadTokenMono(String clientAlias) {

        var secret = properties.getClients().get(clientAlias).getClientSecret();

        if (secret == null) {
            log.warn("properties not contained clientSecret or initialization error");
            throw new RuntimeException("Client Secret Not Found");
        }

        var reqBody = new TechTokenRequest(clientAlias, secret);

        var res = feignClient.getToken(reqBody);

        long ttlMillis = (res.expiresIn() - SAFETY_MARGIN_SEC) * 1000L;
        String accessToken = res.accessToken();

        return new TokenHolder(accessToken, ttlMillis);
    }
}
