package com.mda.lesson.config;


import com.mda.lesson.util.WebClientSettings;
import com.mda.lesson.util.WebClientTimeouts;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@EnableConfigurationProperties(WebClientProperties.class)
public class WebClientApiClientAutoConfiguration {

    @Bean
    public WebClient.Builder webClient(WebClientProperties properties) {
        WebClient.Builder builder = WebClient.builder();
        WebClientTimeouts.apply(builder, properties.resolveDefaults());
        return builder;
    }

    @Bean
    public WebClientSettings webClientSettings(WebClientProperties properties) {
        return new WebClientSettings(properties);
    }
}
