package com.mda.lesson.tokenprovider.autoconfigure;

import com.mda.lesson.tokenprovider.config.TokenProperties;
import com.mda.lesson.tokenprovider.context.AuthContextAspect;
import com.mda.lesson.tokenprovider.context.ClientAliasResolver;
import com.mda.lesson.tokenprovider.flux.ReactiveAuthContextAspect;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@AutoConfiguration(after = TokenProviderAutoConfiguration.class)
@ConditionalOnClass({Aspect.class, ProceedingJoinPoint.class})
@EnableConfigurationProperties(TokenProperties.class)
public class TokenProviderAspectAutoConfiguration {

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    static class ServletAspectConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public AuthContextAspect authContextAspect(ClientAliasResolver aliasResolver) {
            return new AuthContextAspect(aliasResolver);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
    static class ReactiveAspectConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public ReactiveAuthContextAspect reactiveAuthContextAspect(ClientAliasResolver aliasResolver) {
            return new ReactiveAuthContextAspect(aliasResolver);
        }
    }
}
