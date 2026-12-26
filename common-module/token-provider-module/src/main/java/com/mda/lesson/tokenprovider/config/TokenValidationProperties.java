package com.mda.lesson.tokenprovider.config;

import com.mda.lesson.tokenprovider.util.IssuerUtils;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@ConfigurationProperties(prefix = "security.token")
public class TokenValidationProperties implements InitializingBean {

    private boolean enabled = false;
    private Map<String, RealmConfig> realms = new LinkedHashMap<>();
    private List<String> publicPaths = new ArrayList<>();
    private List<RoleMapping> roleMappings = new ArrayList<>();
    private List<String> roleClaimPaths = new ArrayList<>(
            List.of("realm_access.roles", "resource_access.*.roles"));
    private String rolePrefix = "ROLE_";
    private boolean csrfEnabled = false;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Map<String, RealmConfig> getRealms() {
        return realms;
    }

    public void setRealms(Map<String, RealmConfig> realms) {
        this.realms = realms == null ? new LinkedHashMap<>() : realms;
    }

    public List<String> getPublicPaths() {
        return publicPaths;
    }

    public void setPublicPaths(List<String> publicPaths) {
        this.publicPaths = publicPaths == null ? new ArrayList<>() : publicPaths;
    }

    public List<RoleMapping> getRoleMappings() {
        return roleMappings;
    }

    public void setRoleMappings(List<RoleMapping> roleMappings) {
        this.roleMappings = roleMappings == null ? new ArrayList<>() : roleMappings;
    }

    public List<String> getRoleClaimPaths() {
        return roleClaimPaths;
    }

    public void setRoleClaimPaths(List<String> roleClaimPaths) {
        this.roleClaimPaths = roleClaimPaths == null ? new ArrayList<>() : roleClaimPaths;
    }

    public String getRolePrefix() {
        return rolePrefix;
    }

    public void setRolePrefix(String rolePrefix) {
        this.rolePrefix = rolePrefix == null ? "" : rolePrefix;
    }

    public boolean isCsrfEnabled() {
        return csrfEnabled;
    }

    public void setCsrfEnabled(boolean csrfEnabled) {
        this.csrfEnabled = csrfEnabled;
    }

    @Override
    public void afterPropertiesSet() {
        validateEnabledConfig();
    }

    public void validateEnabledConfig() {
        if (!enabled) {
            return;
        }
        if (realms.isEmpty()) {
            throw new IllegalStateException("security.token.enabled=true requires at least one configured realm");
        }
        Set<String> normalizedIssuers = new HashSet<>();
        realms.forEach((name, realm) -> {
            if (realm == null || isBlank(realm.getIssuer())) {
                throw new IllegalStateException("security.token.realms." + name + ".issuer must not be blank");
            }
            if (isBlank(realm.getJwkSetUri())) {
                throw new IllegalStateException("security.token.realms." + name + ".jwk-set-uri must not be blank");
            }
            String normalized = IssuerUtils.normalize(realm.getIssuer());
            if (!normalizedIssuers.add(normalized)) {
                throw new IllegalStateException("security.token.realms." + name
                        + " duplicates issuer after normalization: " + normalized);
            }
        });
        for (RoleMapping mapping : roleMappings) {
            if (mapping == null || isBlank(mapping.getPath()) || isBlank(mapping.getRole())) {
                throw new IllegalStateException("security.token.role-mappings entries require non-blank path and role");
            }
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static class RealmConfig {
        private String issuer;
        private String jwkSetUri;
        private String audience;
        private String clientId;

        public String getIssuer() {
            return issuer;
        }

        public void setIssuer(String issuer) {
            this.issuer = issuer;
        }

        public String getJwkSetUri() {
            return jwkSetUri;
        }

        public void setJwkSetUri(String jwkSetUri) {
            this.jwkSetUri = jwkSetUri;
        }

        public String getAudience() {
            return audience;
        }

        public void setAudience(String audience) {
            this.audience = audience;
        }

        public String getClientId() {
            return clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = clientId;
        }
    }

    public static class RoleMapping {
        private String path;
        private String role;

        public String getPath() {
            return path;
        }

        public void setPath(String path) {
            this.path = path;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }
    }
}
