package com.mda.lesson.tokenprovider.validation;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Converts Keycloak role claims into granted authorities.
 *
 * <p>Supports configurable claim paths with {@code *} matching one map segment,
 * for example {@code realm_access.roles} and {@code resource_access.*.roles}.</p>
 */
public class KeycloakRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    private final List<String> claimPaths;
    private final String rolePrefix;

    public KeycloakRoleConverter() {
        this(List.of("realm_access.roles", "resource_access.*.roles"), "ROLE_");
    }

    public KeycloakRoleConverter(List<String> claimPaths, String rolePrefix) {
        this.claimPaths = claimPaths == null ? List.of() : List.copyOf(claimPaths);
        this.rolePrefix = rolePrefix == null ? "" : rolePrefix;
    }

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        if (jwt == null) {
            return List.of();
        }
        Set<String> roles = new LinkedHashSet<>();
        for (String path : claimPaths) {
            if (path == null || path.isBlank()) {
                continue;
            }
            collectRoles(jwt.getClaims(), path.split("\\."), 0, roles);
        }
        List<GrantedAuthority> authorities = new ArrayList<>(roles.size());
        for (String role : roles) {
            if (role != null && !role.isBlank()) {
                authorities.add(new SimpleGrantedAuthority(rolePrefix + role));
            }
        }
        return authorities;
    }

    private void collectRoles(Object current, String[] segments, int index, Set<String> roles) {
        if (current == null || index >= segments.length) {
            return;
        }
        String segment = segments[index];
        if ("*".equals(segment)) {
            if (current instanceof Map<?, ?> map) {
                for (Object value : map.values()) {
                    collectRoles(value, segments, index + 1, roles);
                }
            }
            return;
        }
        if (!(current instanceof Map<?, ?> map)) {
            return;
        }
        Object next = map.get(segment);
        if (next == null) {
            return;
        }
        if (index == segments.length - 1) {
            addRoles(next, roles);
        } else {
            collectRoles(next, segments, index + 1, roles);
        }
    }

    private void addRoles(Object value, Set<String> roles) {
        if (value instanceof Collection<?> collection) {
            for (Object element : collection) {
                if (element instanceof String role) {
                    roles.add(role);
                }
            }
        } else if (value instanceof String role) {
            roles.add(role);
        }
    }
}
