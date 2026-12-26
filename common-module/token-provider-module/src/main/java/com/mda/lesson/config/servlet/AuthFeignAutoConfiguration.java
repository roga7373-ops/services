package com.mda.lesson.config.servlet;

import com.mda.lesson.client.FeignTokenClient;
import com.mda.lesson.config.TokenProperties;
import com.mda.lesson.interceptor.AuthFeignInterceptor;
import com.mda.lesson.service.TechTokenServiceFeignClientImpl;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;

@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(TokenProperties.class)
//@EnableFeignClients(basePackages = "com.mda.lesson.client")
public class AuthFeignAutoConfiguration {



    @Bean
    @ConditionalOnBean(FeignTokenClient.class)
    public TechTokenServiceFeignClientImpl techTokenServiceFeignClient(FeignTokenClient feignTokenClient,
                                                                       TokenProperties tokenProviderProperties) {
        return new TechTokenServiceFeignClientImpl(feignTokenClient, tokenProviderProperties);
    }

    @Bean
    @ConditionalOnBean(TechTokenServiceFeignClientImpl.class)
    @DependsOn("techTokenServiceFeignClient")
    public AuthFeignInterceptor authFeignInterceptor(TechTokenServiceFeignClientImpl techTokenServiceFeignClient) {
        return new AuthFeignInterceptor(techTokenServiceFeignClient);
    }
}
