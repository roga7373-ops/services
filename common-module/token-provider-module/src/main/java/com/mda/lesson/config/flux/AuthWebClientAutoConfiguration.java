package com.mda.lesson.config.flux;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mda.lesson.client.KeycloakWebclientTokenClient;
import com.mda.lesson.config.TokenProperties;
import com.mda.lesson.interceptor.AuthWebClientFilter;
import com.mda.lesson.interceptor.CustomReactiveAuthenticationEntryPoint;
import com.mda.lesson.service.TechTokenServiceWebClientImpl;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@EnableConfigurationProperties(TokenProperties.class)
public class AuthWebClientAutoConfiguration {

    @Bean
    @ConditionalOnClass(WebClient.class)
    public KeycloakWebclientTokenClient keycloakWebclientTokenClient(WebClient.Builder webClient, TokenProperties tokenProviderProperties ) {
        return new KeycloakWebclientTokenClient(webClient, tokenProviderProperties);
    }

    @Bean
    public TechTokenServiceWebClientImpl techTokenServiceWebClient(KeycloakWebclientTokenClient keycloakWebclientTokenClient) {
        return new TechTokenServiceWebClientImpl(keycloakWebclientTokenClient);
    }

    @Bean
    public AuthWebClientFilter authWebClientFilter(TechTokenServiceWebClientImpl techTokenServiceWebClient) {
        return new AuthWebClientFilter(techTokenServiceWebClient);
    }

    @Bean(name = "fluxCustomAuthenticationEntryPoint")
    public CustomReactiveAuthenticationEntryPoint customAuthenticationEntryPoint(ObjectMapper objectMapper) {
        return new CustomReactiveAuthenticationEntryPoint(objectMapper);
    }
}
