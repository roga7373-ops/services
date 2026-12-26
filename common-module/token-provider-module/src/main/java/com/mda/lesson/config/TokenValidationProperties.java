package com.mda.lesson.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "security.token")
@Getter
@Setter
public class TokenValidationProperties {
    private boolean enabled = false;
    private Map<String, RealmConfig> realms;
    private List<String> publicPaths = new ArrayList<>();
    private List<RoleMapping> roleMappings = new ArrayList<>();

    @Getter
    @Setter
    public static class RealmConfig {
        private String issuer;
        private String jwkSetUri;
        private String audience;
        private String clientId;
    }

    @Getter
    @Setter
    public static class RoleMapping {
        private String path;
        private String role;
        // getters/setters...
    }
}
