package com.mda.lesson.tokenprovider.technical;

import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/**
 * Validates and builds the token-service endpoint URI from configuration.
 */
public final class TokenServiceUri {

    private static final String TOKEN_PATH = "/v1/keycloak/tech/token";

    private TokenServiceUri() {
    }

    public static URI buildTokenUri(String baseUrl) {
        URI base = parseBaseUri(baseUrl);
        return UriComponentsBuilder.fromUri(base)
                .path(TOKEN_PATH)
                .build()
                .toUri();
    }

    public static URI parseBaseUri(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new TokenProviderException("token.provider.url-token-service must not be blank");
        }
        String normalizedBaseUrl = baseUrl.trim();
        while (normalizedBaseUrl.endsWith("/")) {
            normalizedBaseUrl = normalizedBaseUrl.substring(0, normalizedBaseUrl.length() - 1);
        }
        URI base;
        try {
            base = URI.create(normalizedBaseUrl);
        } catch (IllegalArgumentException ex) {
            throw new TokenProviderException("token.provider.url-token-service is not a valid URI", ex);
        }
        String scheme = base.getScheme();
        if (scheme == null || (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme))
                || base.getHost() == null || base.getHost().isBlank()) {
            throw new TokenProviderException("token.provider.url-token-service must be an absolute http(s) URL");
        }
        if (base.getUserInfo() != null) {
            throw new TokenProviderException("token.provider.url-token-service must not contain user info");
        }
        return base;
    }
}
