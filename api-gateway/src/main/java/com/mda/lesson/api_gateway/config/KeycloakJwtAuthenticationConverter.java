package com.mda.lesson.api_gateway.config;

import com.mda.lesson.error_module.exception.UnauthorizedException;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.CollectionUtils;
import reactor.core.publisher.Flux;

public class KeycloakJwtAuthenticationConverter implements Converter<Jwt, Flux<GrantedAuthority>> {
    @Override
    public Flux<GrantedAuthority> convert(Jwt source) {
        var roles = source.getClaimAsStringList("roles");
        if (CollectionUtils.isEmpty(roles)) {
            throw new UnauthorizedException("No roles found");
        }
        return Flux.fromIterable(roles.stream()
            .map(SimpleGrantedAuthority::new)
                .toList());

    }
}
