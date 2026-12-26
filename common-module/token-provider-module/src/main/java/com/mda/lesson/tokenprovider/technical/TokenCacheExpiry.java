package com.mda.lesson.tokenprovider.technical;

import com.github.benmanes.caffeine.cache.Expiry;

import java.time.Clock;
import java.time.Duration;

/**
 * Shared Caffeine expiry policy for cached technical tokens.
 */
final class TokenCacheExpiry implements Expiry<String, TokenHolder> {

    private final Clock clock;

    private TokenCacheExpiry(Clock clock) {
        this.clock = clock;
    }

    static Expiry<String, TokenHolder> create(Clock clock) {
        return new TokenCacheExpiry(clock);
    }

    @Override
    public long expireAfterCreate(String key, TokenHolder value, long currentTime) {
        return remainingNanos(value);
    }

    @Override
    public long expireAfterUpdate(String key, TokenHolder value, long currentTime, long currentDuration) {
        return remainingNanos(value);
    }

    @Override
    public long expireAfterRead(String key, TokenHolder value, long currentTime, long currentDuration) {
        return remainingNanos(value);
    }

    private long remainingNanos(TokenHolder value) {
        return Math.max(0L, Duration.between(clock.instant(), value.expiresAt()).toNanos());
    }
}
