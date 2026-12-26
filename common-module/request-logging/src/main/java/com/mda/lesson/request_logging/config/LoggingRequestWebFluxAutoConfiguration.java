package com.mda.lesson.request_logging.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mda.lesson.request_logging.interceptor.flux.HttpLoggingClientFilter;
import com.mda.lesson.request_logging.interceptor.flux.HttpLoggingWebFilter;
import com.mda.lesson.request_logging.service.HttpLoggingService;
import com.mda.lesson.request_logging.service.MaskingService;
import com.mda.lesson.request_logging.util.DescriptionResolverFacade;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;

@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@EnableConfigurationProperties(LoggingProperties.class)
public class LoggingRequestWebFluxAutoConfiguration {

    @Bean
    public HttpLoggingWebFilter httpLoggingWebFilter(LoggingProperties loggingProperties,
                                                     HttpLoggingService httpLoggingService) {
        return new HttpLoggingWebFilter(loggingProperties, httpLoggingService);
    }

    @Bean
    @Qualifier("customHttpLoggingClientFilter")
    public ExchangeFilterFunction clientLoggingFilter(HttpLoggingService service, LoggingProperties loggingProperties) {
        return new HttpLoggingClientFilter(service, loggingProperties).build();
    }

}
