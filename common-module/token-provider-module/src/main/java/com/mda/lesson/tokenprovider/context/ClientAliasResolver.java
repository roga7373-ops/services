package com.mda.lesson.tokenprovider.context;

import com.mda.lesson.tokenprovider.config.TokenProperties;
import com.mda.lesson.tokenprovider.technical.TokenProviderException;
import com.mda.lesson.tokenprovider.technical.TokenServiceUri;
import org.springframework.core.env.Environment;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ClientAliasResolver {

    private final TokenProperties properties;
    private final Environment environment;

    public ClientAliasResolver(TokenProperties properties, Environment environment) {
        this.properties = properties;
        this.environment = environment;
    }

    public String resolveAlias(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            throw new TokenProviderException("Client alias must not be blank");
        }
        String resolved;
        try {
            resolved = environment.resolveRequiredPlaceholders(rawValue);
        } catch (IllegalArgumentException ex) {
            throw new TokenProviderException("Unresolved client alias value: " + rawValue, ex);
        }
        Map<String, TokenProperties.ClientProperties> clients = properties.getClients();
        String canonicalAlias;
        if (clients.containsKey(resolved)) {
            canonicalAlias = resolved;
        } else {
            List<String> matchesByClientId = new ArrayList<>();
            for (Map.Entry<String, TokenProperties.ClientProperties> entry : clients.entrySet()) {
                if (entry.getValue() != null && resolved.equals(entry.getValue().getClientId())) {
                    matchesByClientId.add(entry.getKey());
                }
            }
            if (matchesByClientId.size() == 1) {
                canonicalAlias = matchesByClientId.get(0);
            } else if (matchesByClientId.size() > 1) {
                throw new TokenProviderException("Ambiguous client alias '" + resolved + "' matches several clients: "
                        + matchesByClientId);
            } else {
                throw new TokenProviderException("Unknown client alias: " + resolved);
            }
        }
        TokenServiceUri.buildTokenUri(properties.getUrlTokenService());
        return canonicalAlias;
    }

    public ResolvedClientCredentials resolveCredentials(String alias) {
        if (alias == null || alias.isBlank()) {
            throw new TokenProviderException("Client alias must not be blank");
        }
        TokenProperties.ClientProperties client = properties.getClients().get(alias);
        if (client == null) {
            throw new TokenProviderException("Unknown client alias: " + alias);
        }
        if (client.getClientId() == null || client.getClientId().isBlank()) {
            throw new TokenProviderException("clientId is not configured for client alias: " + alias);
        }
        if (client.getClientSecret() == null || client.getClientSecret().isBlank()) {
            throw new TokenProviderException("clientSecret is not configured for client alias: " + alias);
        }
        return new ResolvedClientCredentials(alias, client.getClientId(), client.getClientSecret());
    }

    public record ResolvedClientCredentials(String alias, String clientId, String clientSecret) {
        @Override
        public String toString() {
            return "ResolvedClientCredentials[alias=" + alias + ", clientId=" + clientId + "]";
        }
    }
}
