package com.mda.lesson.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;

@ConfigurationProperties(prefix = "token.provider")
@Getter
@Setter
public class TokenProperties {
    private String urlTokenService;
    private HashMap<String, ClientProperties> clients = new HashMap<>();

    @Setter
    @Getter
    public static class ClientProperties {
        // getters/setters
        private String clientId;
        private String clientSecret;

    }
}
