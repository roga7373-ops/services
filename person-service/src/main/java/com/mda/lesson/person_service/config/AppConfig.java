package com.mda.lesson.person_service.config;

import com.mda.lesson.person_service.rest.ServiceFeignClient;
import com.mda.lesson.time.api.TimeSeriesApiClient;
import feign.Logger;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import java.time.Clock;

@Configuration
@EnableFeignClients(basePackageClasses = {TimeSeriesApiClient.class, ServiceFeignClient.class})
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
        return Logger.Level.BASIC;
    }
}
