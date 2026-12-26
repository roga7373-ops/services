package com.mda.lesson.tokenprovider.autoconfigure;

import com.mda.lesson.tokenprovider.config.TokenProperties;
import com.mda.lesson.tokenprovider.context.ClientAliasResolver;
import com.mda.lesson.tokenprovider.technical.AuthFeignInterceptor;
import com.mda.lesson.tokenprovider.technical.FeignTokenClient;
import com.mda.lesson.tokenprovider.technical.FeignTokenRetryCapability;
import com.mda.lesson.tokenprovider.technical.RetrySleeper;
import com.mda.lesson.tokenprovider.technical.TechTokenServiceFeignClientImpl;
import com.mda.lesson.tokenprovider.technical.TechnicalTokenProvider;
import com.mda.lesson.tokenprovider.technical.TokenProviderMetrics;
import com.mda.lesson.tokenprovider.technical.TokenServiceUri;
import feign.Feign;
import feign.RequestInterceptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@AutoConfiguration(
        after = TokenProviderAutoConfiguration.class,
        afterName = "org.springframework.cloud.openfeign.FeignAutoConfiguration"
)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({Feign.class, RequestInterceptor.class, FeignClient.class})
@Conditional(TokenServiceUrlCondition.class)
@EnableConfigurationProperties(TokenProperties.class)
public class TokenFeignAutoConfiguration {

    @Configuration(proxyBeanMethods = false)
    static class FeignTokenClientRegistration {

        @Bean
        @ConditionalOnMissingBean
        public RetrySleeper tokenProviderRetrySleeper() {
            return Thread::sleep;
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "org.springframework.cloud.openfeign.EnableFeignClients")
    @EnableFeignClients(clients = FeignTokenClient.class)
    static class FeignClientsRegistration {
    }

    @Bean
    @ConditionalOnBean(FeignTokenClient.class)
    @ConditionalOnMissingBean(TechnicalTokenProvider.class)
    public TechnicalTokenProvider technicalTokenProvider(
            FeignTokenClient feignTokenClient,
            TokenProperties properties,
            ClientAliasResolver aliasResolver,
            ObjectProvider<Clock> clockProvider,
            ObjectProvider<RetrySleeper> sleeperProvider,
            ObjectProvider<TokenProviderMetrics> metricsProvider
    ) {
        TokenServiceUri.parseBaseUri(properties.getUrlTokenService());
        return new TechTokenServiceFeignClientImpl(
                feignTokenClient,
                properties,
                aliasResolver,
                clockProvider.getIfAvailable(Clock::systemUTC),
                sleeperProvider.getIfAvailable(() -> Thread::sleep),
                metricsProvider.getIfAvailable(TokenProviderMetrics::noop));
    }

    @Bean
    @ConditionalOnMissingBean
    public AuthFeignInterceptor authFeignInterceptor(TechnicalTokenProvider tokenProvider) {
        return new AuthFeignInterceptor(tokenProvider);
    }

    @Bean
    @ConditionalOnMissingBean
    public FeignTokenRetryCapability feignTokenRetryCapability(TechnicalTokenProvider tokenProvider) {
        return new FeignTokenRetryCapability(tokenProvider);
    }
}
