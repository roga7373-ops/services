package com.mda.lesson.config.flux;

import com.mda.lesson.config.TokenValidationProperties;
import com.mda.lesson.interceptor.CustomReactiveAuthenticationEntryPoint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.authentication.ReactiveAuthenticationManagerResolver;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.util.PathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@ConditionalOnProperty(name = "security.token.enabled", havingValue = "true", matchIfMissing = false)
@EnableConfigurationProperties(TokenValidationProperties.class)
@AutoConfiguration()
@Slf4j
@EnableWebFluxSecurity
public class ApiReactiveSecurityAutoConfiguration {

    //toDO сделать обработку пубуличных путей раньше чем проверку токена

    @Bean(name = "springSecurityWebFilterChain")
    @Primary
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http,
            @Qualifier("customReactiveAuthenticationManagerResolver") ReactiveAuthenticationManagerResolver<ServerWebExchange> resolver,
            @Qualifier("fluxCustomAuthenticationEntryPoint") CustomReactiveAuthenticationEntryPoint entryPoint,
            TokenValidationProperties tokenValidationProperties,
            ObjectProvider<Customizer<ServerHttpSecurity.AuthorizeExchangeSpec>> authCustomizers,
            PathMatcher pathMatcher
    ) {
        log.debug(">>> Creating custom SecurityWebFilterChain");
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .exceptionHandling(ex -> ex.authenticationEntryPoint(entryPoint))
                .authorizeExchange(exchangeSpec -> {
                        if (!tokenValidationProperties.getPublicPaths().isEmpty()) {
                            exchangeSpec.pathMatchers(tokenValidationProperties.getPublicPaths().toArray(new String[0]))
                                    .permitAll();
                        }
                        tokenValidationProperties.getRoleMappings().forEach(rm -> {
                            exchangeSpec.pathMatchers(rm.getPath()).hasAuthority(rm.getRole());
                        });
                       authCustomizers.orderedStream().forEach(customizer -> {
                           customizer.customize(exchangeSpec);
                        });
                        exchangeSpec.anyExchange().authenticated();
                    }
                )
                .oauth2ResourceServer(oauth2 ->
                        oauth2
                                .authenticationManagerResolver(resolver)
                                .bearerTokenConverter(exchange -> {

                                    String path = exchange.getRequest().getURI().getPath();

                                    if (tokenValidationProperties.getPublicPaths().stream()
                                            .anyMatch(pattern -> pathMatcher.match(pattern, path))) {
                                        return Mono.empty(); // ❗ полностью пропускаем аутентификацию
                                    }

                                    String auth = exchange.getRequest()
                                            .getHeaders()
                                            .getFirst("Authorization");

                                    if (auth == null || !auth.startsWith("Bearer ")) {
                                        return Mono.empty(); // 🔥 КРИТИЧНО
                                    }

                                    return Mono.just(
                                            new BearerTokenAuthenticationToken(auth.substring(7))
                                    );
                                })
                                .authenticationEntryPoint(entryPoint)

                )
                .build();
    }

}
