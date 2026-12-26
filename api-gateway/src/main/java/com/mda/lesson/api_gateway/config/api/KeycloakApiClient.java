package com.mda.lesson.api_gateway.config.api;

import com.mda.lesson.keycloak.ApiClient;
import com.mda.lesson.keycloak.api.AuthApi;
import com.mda.lesson.keycloak.api.UsersApi;

import com.mda.lesson.util.WebClientSettings;
import com.mda.lesson.util.WebClientTimeouts;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class KeycloakApiClient {

    @Value("${auth.url:http://localhost:8093}")
    private String basePath;

    @Bean
    ApiClient apiClient(
            WebClient.Builder builder,
            WebClientSettings webClientSettings,
            @Qualifier("clientLoggingFilter") ExchangeFilterFunction clientLoggingFilter
    ) {

        WebClientTimeouts.apply(builder, webClientSettings.resolvedEndpointSettings("keycloack"));
        ApiClient apiClient = new ApiClient(builder
                .filter(clientLoggingFilter)
                .build());
        apiClient.setBasePath(basePath);
        return apiClient;
    }

    @Bean(name = "authApiClientFlux")
    AuthApi authApiClient(ApiClient client) {
        return new AuthApi(client);
    }

    @Bean(name = "usersApiClientFlux")
    UsersApi usersApiClient(ApiClient client) {
        return new UsersApi(client);
    }
}
