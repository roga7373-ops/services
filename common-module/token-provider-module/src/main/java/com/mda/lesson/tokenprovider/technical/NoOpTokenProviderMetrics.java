package com.mda.lesson.tokenprovider.technical;

public final class NoOpTokenProviderMetrics implements TokenProviderMetrics {

    public static final NoOpTokenProviderMetrics INSTANCE = new NoOpTokenProviderMetrics();

    private NoOpTokenProviderMetrics() {
    }

    @Override
    public void cacheHit(String alias) {
    }

    @Override
    public void cacheMiss(String alias) {
    }

    @Override
    public void tokenLoaded(String alias, long durationNanos) {
    }

    @Override
    public void tokenError(String alias) {
    }
}
