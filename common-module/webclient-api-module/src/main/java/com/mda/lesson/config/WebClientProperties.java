package com.mda.lesson.config;

import com.mda.lesson.util.ResolvedEndpointSettings;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Getter
@Setter
@ConfigurationProperties(prefix = "application.web-client")
public class WebClientProperties {

    private EndpointConfig defaults = new EndpointConfig();

    private Map<String, EndpointConfig> endpoints = new HashMap<>();

    public ResolvedEndpointSettings resolveDefaults() {
        return ResolvedEndpointSettings.fromDefaultsYaml(defaults);
    }

    public ResolvedEndpointSettings resolveEntity(EndpointConfig endpointConfig) {
        return resolveDefaults().mergeWith(endpointConfig);
    }

    @Getter
    @Setter
    public static class EndpointConfig {
        private Duration connectTimeout;
        private Duration responseTimeout;
        private DataSize maxInMemorySize;
    }
}
