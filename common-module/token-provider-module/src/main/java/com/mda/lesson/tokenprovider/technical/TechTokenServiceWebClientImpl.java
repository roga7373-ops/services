package com.mda.lesson.tokenprovider.technical;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.mda.lesson.tokenprovider.config.TokenProperties;
import com.mda.lesson.tokenprovider.context.ClientAliasResolver;
import com.mda.lesson.tokenprovider.context.ClientAliasResolver.ResolvedClientCredentials;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

@Slf4j
public class TechTokenServiceWebClientImpl implements ReactiveTechnicalTokenProvider {

    private final WebClientTokenClient tokenClient;
    private final TokenProperties properties;
    private final ClientAliasResolver aliasResolver;
    private final Clock clock;
    private final TokenProviderMetrics metrics;
    private final AsyncCache<String, TokenHolder> cache;

    public TechTokenServiceWebClientImpl(
            WebClientTokenClient tokenClient,
            TokenProperties properties,
            ClientAliasResolver aliasResolver,
            Clock clock,
            TokenProviderMetrics metrics
    ) {
        this.tokenClient = tokenClient;
        this.properties = properties;
        this.aliasResolver = aliasResolver;
        this.clock = clock == null ? Clock.systemUTC() : clock;
        this.metrics = metrics == null ? TokenProviderMetrics.noop() : metrics;
        this.cache = Caffeine.newBuilder()
                .maximumSize(1000)
                .expireAfter(TokenCacheExpiry.create(clock))
                .buildAsync();
    }

    @Override
    public Mono<String> getToken(String clientAlias) {
        return Mono.defer(() -> {
            String alias = aliasResolver.resolveAlias(clientAlias);
            TokenHolder cached = cache.synchronous().getIfPresent(alias);
            if (cached != null && !cached.isExpired(clock)) {
                metrics.cacheHit(alias);
                return Mono.just(cached.accessToken());
            }
            if (cached != null) {
                cache.synchronous().invalidate(alias);
            }
            metrics.cacheMiss(alias);
            return Mono.fromFuture(() -> cache.get(alias,
                            (key, executor) -> loadToken(key).toFuture()))
                    .map(TokenHolder::accessToken)
                    .onErrorMap(ex -> wrapError(alias, ex))
                    .doOnError(ex -> {
                        metrics.tokenError(alias);
                        cache.synchronous().invalidate(alias);
                    });
        });
    }

    @Override
    public Mono<Void> invalidate(String clientAlias) {
        return Mono.fromRunnable(() -> cache.synchronous().invalidate(aliasResolver.resolveAlias(clientAlias)));
    }

    private Mono<TokenHolder> loadToken(String clientAlias) {
        return Mono.defer(() -> {
            ResolvedClientCredentials credentials = aliasResolver.resolveCredentials(clientAlias);
            long start = System.nanoTime();
            Mono<TokenResponseResult> responseMono = tokenClient
                    .getToken(credentials.clientId(), credentials.clientSecret())
                    .map(TokenResponseResult::new);
            int maxRetries = Math.max(0, properties.getMaxRetries());
            if (maxRetries > 0) {
                responseMono = responseMono.retryWhen(Retry.backoff(maxRetries,
                                Duration.ofMillis(Math.max(1L, properties.getRetryBackoffMs())))
                        .maxBackoff(Duration.ofSeconds(5))
                        .jitter(0.5)
                        .filter(this::isTransient));
            }
            return responseMono.map(result -> {
                TokenHolder holder = TokenResponseValidator.toTokenHolder(
                        result.response(), clientAlias, clock);
                metrics.tokenLoaded(clientAlias, System.nanoTime() - start);
                return holder;
            });
        });
    }

    private boolean isTransient(Throwable throwable) {
        Throwable unwrapped = unwrap(throwable);
        if (unwrapped instanceof WebClientRequestException || unwrapped instanceof TimeoutException) {
            return true;
        }
        return unwrapped instanceof WebClientResponseException responseException
                && responseException.getStatusCode().is5xxServerError();
    }

    private TokenProviderException wrapError(String clientAlias, Throwable throwable) {
        Throwable unwrapped = unwrap(throwable);
        if (unwrapped instanceof TokenProviderException tokenProviderException) {
            return tokenProviderException;
        }
        return new TokenProviderException("Failed to fetch technical token for client alias '"
                + clientAlias + "'", unwrapped);
    }

    private Throwable unwrap(Throwable throwable) {
        Throwable current = throwable;
        while ((current instanceof CompletionException || current instanceof ExecutionException)
                && current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }

    private record TokenResponseResult(com.mda.lesson.tokenprovider.dto.TokenResponse response) {
    }
}
