package com.mda.lesson.service;

public class TokenHolder {

    private final String accessToken;
    private final long ttlMillis;

    public TokenHolder(String accessToken, long ttlMillis) {
        this.accessToken = accessToken;
        this.ttlMillis = ttlMillis;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public long getTtlMillis() {
        return ttlMillis;
    }
}
