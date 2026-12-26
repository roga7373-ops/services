package com.mda.lesson.tokenprovider.technical;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.mda.lesson.tokenprovider.config.TokenProperties;
import com.mda.lesson.tokenprovider.context.ClientAliasResolver;
import com.mda.lesson.tokenprovider.context.ClientAliasResolver.ResolvedClientCredentials;
import com.mda.lesson.tokenprovider.dto.TechTokenRequest;
import com.mda.lesson.tokenprovider.dto.TokenResponse;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
public class TechTokenServiceFeignClientImpl implements TechnicalTokenProvider {

    private final FeignTokenClient feignClient;
    private final TokenProperties properties;
    private final ClientAliasResolver aliasResolver;
    private final Clock clock;
    private final RetrySleeper sleeper;
    private final TokenProviderMetrics metrics;
    private final Cache<String, TokenHolder> cache;

    public TechTokenServiceFeignClientImpl(
            FeignTokenClient feignClient,
            TokenProperties properties,
            ClientAliasResolver aliasResolver,
            Clock clock,
            RetrySleeper sleeper,
            TokenProviderMetrics metrics
    ) {
        this.feignClient = feignClient;
        this.properties = properties;
        this.aliasResolver = aliasResolver;
        this.clock = clock == null ? Clock.systemUTC() : clock;
        this.sleeper = sleeper;
        this.metrics = metrics == null ? TokenProviderMetrics.noop() : metrics;
        this.cache = Caffeine.newBuilder()
                .maximumSize(1000)
                .expireAfter(TokenCacheExpiry.create(clock))
                .build();
    }

    @Override
    public String getToken(String clientAlias) {
        String alias = aliasResolver.resolveAlias(clientAlias);
        TokenHolder cached = cache.getIfPresent(alias);
        if (cached != null && !cached.isExpired(clock)) {
            metrics.cacheHit(alias);
            return cached.accessToken();
        }
        if (cached != null) {
            cache.invalidate(alias);
        }
        metrics.cacheMiss(alias);
        return cache.get(alias, this::loadToken).accessToken();
    }

    @Override
    public void invalidate(String clientAlias) {
        cache.invalidate(aliasResolver.resolveAlias(clientAlias));
    }

    private TokenHolder loadToken(String clientAlias) {
        ResolvedClientCredentials credentials = aliasResolver.resolveCredentials(clientAlias);
        int maxRetries = Math.max(0, properties.getMaxRetries());
        int attempt = 0;
        long start = System.nanoTime();
        while (true) {
            try {
                TokenResponse response;
                try (TokenRequestGuard.Scope ignored = TokenRequestGuard.enter()) {
                    response = feignClient.getToken(
                            new TechTokenRequest(credentials.clientId(), credentials.clientSecret()));
                }
                TokenHolder holder = TokenResponseValidator.toTokenHolder(response, clientAlias, clock);
                metrics.tokenLoaded(clientAlias, System.nanoTime() - start);
                return holder;
            } catch (FeignException ex) {
                if (attempt < maxRetries && isRetryable(ex)) {
                    attempt++;
                    sleepBeforeRetry(attempt);
                    continue;
                }
                metrics.tokenError(clientAlias);
                throw new TokenProviderException("Failed to fetch technical token for client alias '"
                        + clientAlias + "': HTTP " + ex.status(), ex);
            } catch (TokenProviderException ex) {
                metrics.tokenError(clientAlias);
                throw ex;
            } catch (RuntimeException ex) {
                metrics.tokenError(clientAlias);
                throw new TokenProviderException("Failed to fetch technical token for client alias '"
                        + clientAlias + "'", ex);
            }
        }
    }

    private boolean isRetryable(FeignException ex) {
        int status = ex.status();
        return status < 0 || status >= 500;
    }

    private void sleepBeforeRetry(int attempt) {
        long base = Math.max(0L, properties.getRetryBackoffMs());
        if (base == 0L) {
            return;
        }
        long delay = Math.min(10_000L, base * (1L << Math.min(attempt - 1, 10)));
        long jittered = Math.round(delay * (0.5 + ThreadLocalRandom.current().nextDouble() * 0.5));
        try {
            sleeper.sleep(Math.max(1L, jittered));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new TokenProviderException("Interrupted while waiting to retry token request", ex);
        }
    }
}
