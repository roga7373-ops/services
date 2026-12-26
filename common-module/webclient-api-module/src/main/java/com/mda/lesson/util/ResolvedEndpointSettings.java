package com.mda.lesson.util;

import com.mda.lesson.config.WebClientProperties;
import org.springframework.util.unit.DataSize;

import java.time.Duration;

/**
 * Effective timeouts and buffer limits for one outbound WebClient.
 */
public record ResolvedEndpointSettings(
        Duration connectTimeout,
        Duration responseTimeout,
        DataSize maxInMemorySize
) {

    private static final Duration FALLBACK_CONNECT = Duration.ofSeconds(5);
    private static final Duration FALLBACK_RESPONSE = Duration.ofSeconds(30);
    private static final DataSize FALLBACK_MEMORY = DataSize.ofMegabytes(2);

    public static ResolvedEndpointSettings fromDefaultsYaml(WebClientProperties.EndpointConfig yaml) {
        if (yaml == null) {
            return hardcodedFallback();
        }
        return new ResolvedEndpointSettings(
                firstNonNull(yaml.getConnectTimeout(), FALLBACK_CONNECT),
                firstNonNull(yaml.getResponseTimeout(), FALLBACK_RESPONSE),
                firstNonNull(yaml.getMaxInMemorySize(), FALLBACK_MEMORY)
        );
    }

    public ResolvedEndpointSettings mergeWith(WebClientProperties.EndpointConfig override) {
        if (override == null) {
            return this;
        }
        return new ResolvedEndpointSettings(
                firstNonNull(override.getConnectTimeout(), connectTimeout),
                firstNonNull(override.getResponseTimeout(), responseTimeout),
                firstNonNull(override.getMaxInMemorySize(), maxInMemorySize)
        );
    }

    private static ResolvedEndpointSettings hardcodedFallback() {
        return new ResolvedEndpointSettings(FALLBACK_CONNECT, FALLBACK_RESPONSE, FALLBACK_MEMORY);
    }

    private static <T> T firstNonNull(T preferred, T fallback) {
        return preferred != null ? preferred : fallback;
    }
}
