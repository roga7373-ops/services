package com.mda.lesson.tokenprovider.technical;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import java.time.Duration;

public class MicrometerTokenProviderMetrics implements TokenProviderMetrics {

    private final MeterRegistry registry;

    public MicrometerTokenProviderMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    @Override
    public void cacheHit(String alias) {
        registry.counter("token.provider.cache.hits", "client", alias).increment();
    }

    @Override
    public void cacheMiss(String alias) {
        registry.counter("token.provider.cache.misses", "client", alias).increment();
    }

    @Override
    public void tokenLoaded(String alias, long durationNanos) {
        Timer.builder("token.provider.fetch")
                .tag("client", alias)
                .register(registry)
                .record(Duration.ofNanos(durationNanos));
    }

    @Override
    public void tokenError(String alias) {
        registry.counter("token.provider.fetch.errors", "client", alias).increment();
    }
}
