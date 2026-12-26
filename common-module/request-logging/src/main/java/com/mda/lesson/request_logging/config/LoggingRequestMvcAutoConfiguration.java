package com.mda.lesson.request_logging.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mda.lesson.request_logging.interceptor.mvc.HttpLoggingFilter;
import com.mda.lesson.request_logging.service.HttpLoggingService;
import com.mda.lesson.request_logging.service.MaskingService;
import com.mda.lesson.request_logging.util.DescriptionResolverFacade;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(LoggingProperties.class)
public class LoggingRequestMvcAutoConfiguration {

    @Bean
    public FilterRegistrationBean<HttpLoggingFilter> httpLoggingFilter(
            HttpLoggingService httpLoggingService,
            LoggingProperties loggingProperties) {

        HttpLoggingFilter filter = new HttpLoggingFilter(httpLoggingService, loggingProperties);

        FilterRegistrationBean<HttpLoggingFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(filter);
        Integer order = loggingProperties.getOrder();
        registration.setOrder(order != null ? order : Integer.MAX_VALUE);

        return registration;
    }
}
