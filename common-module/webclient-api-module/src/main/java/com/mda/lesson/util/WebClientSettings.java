package com.mda.lesson.util;

import com.mda.lesson.config.WebClientProperties;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class WebClientSettings {

    private final WebClientProperties properties;

    private WebClientProperties.EndpointConfig getEndpointConfig(String endpoint) {
        return properties.getEndpoints().get(endpoint);
    }

    public ResolvedEndpointSettings resolvedEndpointSettings(String endpointConfig) {
        return properties.resolveEntity(getEndpointConfig(endpointConfig));
    }
}
