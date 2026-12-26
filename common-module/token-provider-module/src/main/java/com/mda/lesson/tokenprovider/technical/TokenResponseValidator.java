package com.mda.lesson.tokenprovider.technical;

import com.mda.lesson.tokenprovider.dto.TokenResponse;

import java.time.Clock;
import java.time.Instant;

public final class TokenResponseValidator {

    private static final long MAX_SAFETY_MARGIN_MS = 60_000L;

    private TokenResponseValidator() {
    }

    public static TokenHolder toTokenHolder(TokenResponse response, String clientAlias, Clock clock) {
        if (response == null) {
            throw new TokenProviderException("Empty token response for client alias: " + clientAlias);
        }
        if (response.accessToken() == null || response.accessToken().isBlank()) {
            throw new TokenProviderException("Token response has blank access_token for client alias: " + clientAlias);
        }
        if (response.expiresIn() == null || response.expiresIn() <= 0) {
            throw new TokenProviderException("Token response has invalid expires_in for client alias: " + clientAlias);
        }
        if (response.tokenType() == null || !"Bearer".equalsIgnoreCase(response.tokenType().trim())) {
            throw new TokenProviderException("Token response has unsupported token_type for client alias: " + clientAlias);
        }
        long expiresInMs;
        try {
            expiresInMs = Math.multiplyExact(response.expiresIn(), 1000L);
        } catch (ArithmeticException ex) {
            throw new TokenProviderException("Token response expires_in is out of range for client alias: " + clientAlias, ex);
        }
        long safetyMarginMs = Math.min(MAX_SAFETY_MARGIN_MS, expiresInMs / 2);
        long ttlMs = expiresInMs - safetyMarginMs;
        Instant expiresAt = clock.instant().plusMillis(ttlMs);
        return new TokenHolder(response.accessToken(), expiresAt);
    }
}
