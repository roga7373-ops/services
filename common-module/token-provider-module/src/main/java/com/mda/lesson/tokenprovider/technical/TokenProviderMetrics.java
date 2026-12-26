package com.mda.lesson.tokenprovider.technical;

public interface TokenProviderMetrics {

    void cacheHit(String alias);

    void cacheMiss(String alias);

    void tokenLoaded(String alias, long durationNanos);

    void tokenError(String alias);

    static TokenProviderMetrics noop() {
        return NoOpTokenProviderMetrics.INSTANCE;
    }
}
