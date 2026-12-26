package com.mda.lesson.tokenprovider.autoconfigure;

import com.mda.lesson.tokenprovider.config.TokenValidationProperties;
import com.mda.lesson.tokenprovider.error.CustomReactiveAccessDeniedHandler;
import com.mda.lesson.tokenprovider.error.CustomReactiveAuthenticationEntryPoint;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.authentication.ReactiveAuthenticationManagerResolver;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.web.server.ServerWebExchange;

@AutoConfiguration(
        after = TokenReactiveAutoConfiguration.class,
        beforeName = "org.springframework.boot.autoconfigure.security.reactive.ReactiveSecurityAutoConfiguration"
)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@ConditionalOnProperty(name = "security.token.enabled", havingValue = "true", matchIfMissing = false)
@EnableConfigurationProperties(TokenValidationProperties.class)
@EnableWebFluxSecurity
public class ApiReactiveSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(SecurityWebFilterChain.class)
    public SecurityWebFilterChain springSecurityWebFilterChain(
            ServerHttpSecurity http,
            ReactiveAuthenticationManagerResolver<ServerWebExchange> resolver,
            CustomReactiveAuthenticationEntryPoint entryPoint,
            CustomReactiveAccessDeniedHandler accessDeniedHandler,
            TokenValidationProperties properties,
            ObjectProvider<Customizer<ServerHttpSecurity.AuthorizeExchangeSpec>> authCustomizers
    ) {
        if (!properties.isCsrfEnabled()) {
            http.csrf(ServerHttpSecurity.CsrfSpec::disable);
        }
        http
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeExchange(exchangeSpec -> {
                    if (!properties.getPublicPaths().isEmpty()) {
                        exchangeSpec.pathMatchers(properties.getPublicPaths().toArray(new String[0]))
                                .permitAll();
                    }
                    properties.getRoleMappings().forEach(rule ->
                            exchangeSpec.pathMatchers(rule.getPath()).hasAuthority(rule.getRole()));
                    authCustomizers.orderedStream().forEach(customizer -> customizer.customize(exchangeSpec));
                    exchangeSpec.anyExchange().authenticated();
                })
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationManagerResolver(resolver)
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler));
        return http.build();
    }
}
