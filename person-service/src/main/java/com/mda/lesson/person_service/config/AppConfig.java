package com.mda.lesson.person_service.config;

import com.mda.lesson.aspect.AuthContextAspect;
import com.mda.lesson.client.FeignTokenClient;
import com.mda.lesson.config.TokenValidationProperties;
import com.mda.lesson.person_service.rest.ServiceFeignClient;
import com.mda.lesson.request_logging.config.LoggingProperties;
import com.mda.lesson.request_logging.util.DescriptionResolverFacade;
import com.mda.lesson.time.api.TimeSeriesApiClient;
import feign.Logger;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.core.env.Environment;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import java.time.Clock;

@Configuration
@EnableFeignClients(basePackageClasses = {TimeSeriesApiClient.class, ServiceFeignClient.class, FeignTokenClient.class})
@ConfigurationPropertiesScan(basePackageClasses = {TokenValidationProperties.class})
@EnableWebSecurity
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class AppConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    @ConditionalOnMissingBean
    public Logger.Level feignLoggerLevel() {
        return Logger.Level.FULL;
    }


    @Bean
    AuthContextAspect authContextAspect(Environment environment) {
        return new AuthContextAspect(environment);
    }

}
