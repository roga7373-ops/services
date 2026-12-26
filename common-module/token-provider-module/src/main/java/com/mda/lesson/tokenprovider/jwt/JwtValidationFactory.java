package com.mda.lesson.tokenprovider.jwt;

import com.mda.lesson.tokenprovider.config.TokenValidationProperties;
import com.mda.lesson.tokenprovider.util.IssuerUtils;
import com.mda.lesson.tokenprovider.validation.AudienceValidator;
import com.mda.lesson.tokenprovider.validation.AzpValidator;
import com.mda.lesson.tokenprovider.validation.KeycloakRoleConverter;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

/**
 * Single source of truth for inbound JWT decoding and validation used by both
 * servlet and reactive stacks.
 */
public final class JwtValidationFactory {

    private JwtValidationFactory() {
    }

    public static List<OAuth2TokenValidator<Jwt>> validators(
            TokenValidationProperties.RealmConfig config,
            Clock clock
    ) {
        Clock effectiveClock = clock == null ? Clock.systemUTC() : clock;
        List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();

        JwtTimestampValidator timestampValidator = new JwtTimestampValidator();
        timestampValidator.setClock(effectiveClock);
        validators.add(timestampValidator);

        String expectedIssuer = IssuerUtils.normalize(config.getIssuer());
        validators.add(jwt -> {
            String actualIssuer = IssuerUtils.normalize(jwt.getClaimAsString("iss"));
            if (expectedIssuer != null && expectedIssuer.equals(actualIssuer)) {
                return OAuth2TokenValidatorResult.success();
            }
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Invalid issuer", null));
        });

        if (config.getAudience() != null && !config.getAudience().isBlank()) {
            validators.add(new AudienceValidator(config.getAudience()));
        }
        if (config.getClientId() != null && !config.getClientId().isBlank()) {
            validators.add(new AzpValidator(config.getClientId()));
        }
        return validators;
    }

    public static JwtDecoder createDecoder(TokenValidationProperties.RealmConfig config, Clock clock) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(config.getJwkSetUri()).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(validators(config, clock)));
        return decoder;
    }

    public static ReactiveJwtDecoder createReactiveDecoder(
            TokenValidationProperties.RealmConfig config,
            Clock clock
    ) {
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withJwkSetUri(config.getJwkSetUri()).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(validators(config, clock)));
        return decoder;
    }

    public static JwtAuthenticationConverter createServletAuthenticationConverter(TokenValidationProperties props) {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter(
                props.getRoleClaimPaths(), props.getRolePrefix()));
        return converter;
    }

    public static Converter<Jwt, ? extends Mono<? extends AbstractAuthenticationToken>>
    createReactiveAuthenticationConverter(TokenValidationProperties props) {
        KeycloakRoleConverter roleConverter = new KeycloakRoleConverter(
                props.getRoleClaimPaths(), props.getRolePrefix());
        ReactiveJwtAuthenticationConverter converter = new ReactiveJwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> Flux.fromIterable(roleConverter.convert(jwt)));
        return converter;
    }
}
