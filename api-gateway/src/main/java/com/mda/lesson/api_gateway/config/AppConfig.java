package com.mda.lesson.api_gateway.config;


import com.mda.lesson.config.WebClientProperties;
import com.mda.lesson.error_module.util.ErrorResponseFactory;
import com.mda.lesson.util.WebClientSettings;
import org.springframework.boot.autoconfigure.http.HttpMessageConverters;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.config.EnableWebFlux;

@Configuration
@EnableWebFlux
@EnableConfigurationProperties({WebClientProperties.class})
public class AppConfig {


    @Bean
    public HttpMessageConverters httpMessageConverters() {
        return new HttpMessageConverters();
    }

    @Bean
    public ErrorResponseFactory errorResponseFactory() {
        return new ErrorResponseFactory();
    }

    @Bean
    public WebClientSettings webClientSettings(WebClientProperties properties) {
        return new WebClientSettings(properties);
    }

}
