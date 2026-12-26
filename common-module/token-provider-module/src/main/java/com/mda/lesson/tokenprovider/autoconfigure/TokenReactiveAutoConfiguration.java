package com.mda.lesson.tokenprovider.autoconfigure;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mda.lesson.tokenprovider.config.TokenValidationProperties;
import com.mda.lesson.tokenprovider.error.CustomReactiveAccessDeniedHandler;
import com.mda.lesson.tokenprovider.error.CustomReactiveAuthenticationEntryPoint;
import com.mda.lesson.tokenprovider.jwt.JwtValidationFactory;
import com.mda.lesson.tokenprovider.util.IssuerUtils;
import com.mda.lesson.tokenprovider.util.ObjectMapperSupport;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.ReactiveAuthenticationManagerResolver;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerReactiveAuthenticationManagerResolver;
import org.springframework.security.oauth2.server.resource.authentication.JwtReactiveAuthenticationManager;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

@AutoConfiguration(after = TokenProviderAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@ConditionalOnProperty(name = "security.token.enabled", havingValue = "true", matchIfMissing = false)
@EnableConfigurationProperties(TokenValidationProperties.class)
public class TokenReactiveAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ReactiveAuthenticationManagerResolver<ServerWebExchange> customReactiveAuthenticationManagerResolver(
            TokenValidationProperties properties,
            ObjectProvider<Clock> clockProvider
    ) {
        Clock clock = clockProvider.getIfAvailable(Clock::systemUTC);
        Converter<Jwt, ? extends Mono<? extends AbstractAuthenticationToken>> authenticationConverter =
                JwtValidationFactory.createReactiveAuthenticationConverter(properties);
        Map<String, ReactiveAuthenticationManager> managers = new HashMap<>();
        properties.getRealms().forEach((name, realm) -> {
            ReactiveJwtDecoder decoder = JwtValidationFactory.createReactiveDecoder(realm, clock);
            JwtReactiveAuthenticationManager manager = new JwtReactiveAuthenticationManager(decoder);
            manager.setJwtAuthenticationConverter(authenticationConverter);
            managers.put(IssuerUtils.normalize(realm.getIssuer()), manager);
        });
        ReactiveAuthenticationManagerResolver<String> issuerResolver =
                issuer -> Mono.justOrEmpty(managers.get(IssuerUtils.normalize(issuer)));
        return new JwtIssuerReactiveAuthenticationManagerResolver(issuerResolver);
    }

    @Bean
    @ConditionalOnMissingBean
    public CustomReactiveAuthenticationEntryPoint reactiveAuthenticationEntryPoint(
            ObjectProvider<ObjectMapper> objectMapperProvider
    ) {
        return new CustomReactiveAuthenticationEntryPoint(
                ObjectMapperSupport.resolve(objectMapperProvider));
    }

    @Bean
    @ConditionalOnMissingBean
    public CustomReactiveAccessDeniedHandler reactiveAccessDeniedHandler(
            ObjectProvider<ObjectMapper> objectMapperProvider
    ) {
        return new CustomReactiveAccessDeniedHandler(
                ObjectMapperSupport.resolve(objectMapperProvider));
    }
}
