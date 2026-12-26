package com.mda.lesson.request_logging.config;


import com.mda.lesson.request_logging.interceptor.mvc.FeignHttpLoggingLogger;
import com.mda.lesson.request_logging.service.HttpLoggingService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(LoggingProperties.class)
public class LoggingRequestFeignClientAutoConfiguration {

    @Bean
    public FeignHttpLoggingLogger feignHttpLoggingLogger(LoggingProperties loggingProperties, HttpLoggingService service) {
        return new FeignHttpLoggingLogger(service, loggingProperties);
    }
}
