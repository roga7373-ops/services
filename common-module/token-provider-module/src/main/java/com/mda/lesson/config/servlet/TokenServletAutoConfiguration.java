package com.mda.lesson.config.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mda.lesson.config.JwtDecoderFactory;
import com.mda.lesson.config.TokenProperties;
import com.mda.lesson.config.TokenValidationProperties;
import com.mda.lesson.converter.KeycloakRoleConverter;
import com.mda.lesson.interceptor.CustomServletAuthenticationEntryPoint;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static com.mda.lesson.util.Util.extractIssuer;

@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(TokenProperties.class)
public class TokenServletAutoConfiguration {

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
        return converter;
    }

    @Bean(name = "customServletAuthenticationEntryPoint")
    public CustomServletAuthenticationEntryPoint customServletAuthenticationEntryPoint(ObjectMapper objectMapper) {
        return new CustomServletAuthenticationEntryPoint(objectMapper);
    }

    @Bean(name = "customAuthenticationManagerResolver")
    public AuthenticationManagerResolver<HttpServletRequest> resolver(TokenValidationProperties props) {
        Map<String, AuthenticationManager> managers = new HashMap<>();

        props.getRealms().forEach((name, realm) -> {

            JwtDecoder decoder = JwtDecoderFactory.create(realm);
            JwtAuthenticationProvider provider = new JwtAuthenticationProvider(decoder);

            ProviderManager manager = new ProviderManager(Collections.singletonList(provider));
            managers.put(realm.getIssuer(), manager);
        });

        return request -> {
            String token = resolveToken(request);
            String issuer = extractIssuer(token);
            AuthenticationManager manager = managers.get(issuer);
            if (manager == null) {
                throw new BadCredentialsException("Unknown issuer");
            }
            return manager;
        };
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");

        if (header == null || !header.startsWith("Bearer ")) {
            throw new JwtException("Missing token");
        }

        return header.substring(7);
    }


}
