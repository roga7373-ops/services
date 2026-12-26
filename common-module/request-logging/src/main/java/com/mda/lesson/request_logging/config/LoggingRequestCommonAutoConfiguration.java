package com.mda.lesson.request_logging.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mda.lesson.request_logging.service.HttpLoggingService;
import com.mda.lesson.request_logging.service.MaskingService;
import com.mda.lesson.request_logging.util.DescriptionResolverFacade;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(LoggingProperties.class)
public class LoggingRequestCommonAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public MaskingService maskingService(ObjectMapper objectMapper, LoggingProperties loggingProperties) {
        return new MaskingService(loggingProperties, objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public DescriptionResolverFacade descriptionResolverFacade(LoggingProperties loggingProperties) {
        return new DescriptionResolverFacade(loggingProperties);
    }

    @Bean
    @ConditionalOnMissingBean
    public HttpLoggingService httpLoggingService(ObjectMapper objectMapper,
                                                 MaskingService maskingService,
                                                 LoggingProperties loggingProperties,
                                                 DescriptionResolverFacade descriptionResolverFacade
    ) {
        return new HttpLoggingService(objectMapper, maskingService, loggingProperties, descriptionResolverFacade);
    }


}
