package com.mda.lesson.config.flux;

import com.mda.lesson.config.TokenValidationProperties;
import com.mda.lesson.validator.AudienceValidator;
import com.mda.lesson.validator.AzpValidator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.ReactiveAuthenticationManagerResolver;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerReactiveAuthenticationManagerResolver;
import org.springframework.security.oauth2.server.resource.authentication.JwtReactiveAuthenticationManager;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@EnableConfigurationProperties(TokenValidationProperties.class)
public class TokenReactiveAutoConfiguration {

    @Bean(name = "customReactiveAuthenticationManagerResolver")
    public ReactiveAuthenticationManagerResolver<ServerWebExchange> authenticationManagerResolver(
            TokenValidationProperties props
    ) {

        Map<String, ReactiveAuthenticationManager> managers = new HashMap<>();

        props.getRealms().forEach((name, realm) -> {

            NimbusReactiveJwtDecoder decoder =
                    NimbusReactiveJwtDecoder.withJwkSetUri(realm.getJwkSetUri())
                            .build();

            List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();

            validators.add(JwtValidators.createDefaultWithIssuer(realm.getIssuer()));

            if (realm.getAudience() != null) {
                validators.add(new AudienceValidator(realm.getAudience()));
            }

            if (realm.getClientId() != null) {
                validators.add(new AzpValidator(realm.getClientId()));
            }

            decoder.setJwtValidator(
                    new DelegatingOAuth2TokenValidator<>(
                            validators
                    )
            );

            JwtReactiveAuthenticationManager manager =
                    new JwtReactiveAuthenticationManager(decoder);

            managers.put(normalize(realm.getIssuer()), manager);
        });

        return new JwtIssuerReactiveAuthenticationManagerResolver(
                issuer -> Mono.justOrEmpty(managers.get(normalize(issuer)))
        );
    }

    private String normalize(String issuer) {
        return issuer == null ? null : issuer.replaceAll("/$", "");
    }


}
