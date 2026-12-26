package com.mda.lesson.config.servlet;

import com.mda.lesson.config.TokenValidationProperties;
import com.mda.lesson.interceptor.CustomServletAuthenticationEntryPoint;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.DefaultSecurityFilterChain;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.stream.Collectors;


@ConditionalOnProperty(name = "security.token.enabled", havingValue = "true", matchIfMissing = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@AutoConfiguration(before = SecurityAutoConfiguration.class)
public class ApiServletSecurityAutoConfiguration {

    DefaultBearerTokenResolver defaultResolver = new DefaultBearerTokenResolver();

    @Bean()
    @Primary
    public SecurityFilterChain securityWebFilterChain(
            HttpSecurity http,
            @Qualifier("customAuthenticationManagerResolver") AuthenticationManagerResolver<HttpServletRequest> resolver,
            @Qualifier("customServletAuthenticationEntryPoint") CustomServletAuthenticationEntryPoint entryPoint,
            TokenValidationProperties tokenValidationProperties,
            ObjectProvider<Customizer<AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry>> authCustomizers,
            PathMatcher pathMatcher
    ) throws Exception {


        return http
                .csrf(AbstractHttpConfigurer::disable)
                .exceptionHandling(ex -> ex.authenticationEntryPoint(entryPoint))
                .authorizeHttpRequests(auth -> {
                    // Сначала применяем наши стандартные правила из properties
                    if (!tokenValidationProperties.getPublicPaths().isEmpty()) {
                        auth.requestMatchers(tokenValidationProperties.getPublicPaths().toArray(new String[0])).permitAll();
                    }
                    tokenValidationProperties.getRoleMappings().forEach(rm -> {
                        auth.requestMatchers(rm.getPath()).hasAuthority(rm.getRole());
                    });
                    // Затем даём сервисам добавить свои правила
                    authCustomizers.orderedStream().forEach(customizer -> customizer.customize(auth));
                    // Всё остальное требует аутентификации
                    auth.anyRequest().authenticated();

                })
                .oauth2ResourceServer(oauth2 ->
                        oauth2
                            .authenticationManagerResolver(resolver)
                            .authenticationEntryPoint(entryPoint)
                            .bearerTokenResolver((request) -> {
                                String path = request.getRequestURI();
                                if (tokenValidationProperties.getPublicPaths().stream()
                                        .anyMatch(pattern -> pathMatcher.match(pattern, path))) {
                                    return null; // ❗ полностью пропускаем аутентификацию
                                }
                                return defaultResolver.resolve(request);
                            })

                )
                .build();

    }
}
