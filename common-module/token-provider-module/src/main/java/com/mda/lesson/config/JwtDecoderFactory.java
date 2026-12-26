package com.mda.lesson.config;

import com.mda.lesson.validator.AudienceValidator;
import com.mda.lesson.validator.AzpValidator;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

public class JwtDecoderFactory {
    public static JwtDecoder create(TokenValidationProperties.RealmConfig config) {

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withJwkSetUri(config.getJwkSetUri())
                .build();

        OAuth2TokenValidator<Jwt> withIssuer =
                JwtValidators.createDefaultWithIssuer(config.getIssuer());

        OAuth2TokenValidator<Jwt> audienceValidator =
                new AudienceValidator(config.getAudience());

        OAuth2TokenValidator<Jwt> azpValidator =
                new AzpValidator(config.getClientId());

        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        withIssuer,
                        audienceValidator,
                        azpValidator
                )
        );

        return decoder;
    }
}
