package com.mda.lesson.tokenprovider.technical;

import java.time.Clock;
import java.time.Instant;

public record TokenHolder(String accessToken, Instant expiresAt) {

    public boolean isExpired(Clock clock) {
        return !clock.instant().isBefore(expiresAt);
    }
}
