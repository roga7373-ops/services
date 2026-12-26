package com.mda.lesson.tokenprovider.autoconfigure;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mda.lesson.tokenprovider.config.TokenValidationProperties;
import com.mda.lesson.tokenprovider.error.CustomServletAccessDeniedHandler;
import com.mda.lesson.tokenprovider.error.CustomServletAuthenticationEntryPoint;
import com.mda.lesson.tokenprovider.jwt.JwtValidationFactory;
import com.mda.lesson.tokenprovider.util.IssuerUtils;
import com.mda.lesson.tokenprovider.util.ObjectMapperSupport;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerAuthenticationManagerResolver;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

@AutoConfiguration(before = SecurityAutoConfiguration.class, after = TokenProviderAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(name = "security.token.enabled", havingValue = "true", matchIfMissing = false)
@EnableConfigurationProperties(TokenValidationProperties.class)
public class TokenServletAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public JwtAuthenticationConverter jwtAuthenticationConverter(TokenValidationProperties properties) {
        return JwtValidationFactory.createServletAuthenticationConverter(properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public AuthenticationManagerResolver<HttpServletRequest> customAuthenticationManagerResolver(
            TokenValidationProperties properties,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            ObjectProvider<Clock> clockProvider
    ) {
        Clock clock = clockProvider.getIfAvailable(Clock::systemUTC);
        Map<String, AuthenticationManager> managers = new HashMap<>();
        properties.getRealms().forEach((name, realm) -> {
            JwtDecoder decoder = JwtValidationFactory.createDecoder(realm, clock);
            JwtAuthenticationProvider provider = new JwtAuthenticationProvider(decoder);
            provider.setJwtAuthenticationConverter(jwtAuthenticationConverter);
            managers.put(IssuerUtils.normalize(realm.getIssuer()), new ProviderManager(provider));
        });
        AuthenticationManagerResolver<String> issuerResolver =
                issuer -> managers.get(IssuerUtils.normalize(issuer));
        return new JwtIssuerAuthenticationManagerResolver(issuerResolver);
    }

    @Bean
    @ConditionalOnMissingBean
    public CustomServletAuthenticationEntryPoint customServletAuthenticationEntryPoint(
            ObjectProvider<ObjectMapper> objectMapperProvider
    ) {
        return new CustomServletAuthenticationEntryPoint(ObjectMapperSupport.resolve(objectMapperProvider));
    }

    @Bean
    @ConditionalOnMissingBean
    public CustomServletAccessDeniedHandler customServletAccessDeniedHandler(
            ObjectProvider<ObjectMapper> objectMapperProvider
    ) {
        return new CustomServletAccessDeniedHandler(ObjectMapperSupport.resolve(objectMapperProvider));
    }
}
