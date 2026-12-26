package com.mda.lesson.api_gateway.config.api;

import com.mda.lesson.person.ApiClient;
import com.mda.lesson.person.api.PersonApi;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class PersonApiClientConfig {

    @Value("${person.url:http://localhost:8092}")
    private String basePath;

    @Bean(name = "apiClientFlux")
    @Primary
    ApiClient apiClient(
            WebClient.Builder builder,
            @Qualifier("clientLoggingFilter") ExchangeFilterFunction clientLoggingFilter
    ) {
        ApiClient apiClient = new ApiClient(
                builder.filter(clientLoggingFilter)
                    .build()
        );
        apiClient.setBasePath(basePath);
        return apiClient;
    }

    @Bean(name = "personApiClientFlux")
    @Primary
    PersonApi personApiClient(ApiClient client) {
        return new PersonApi(client);
    }

}
