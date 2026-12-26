package com.mda.lesson.tokenprovider.autoconfigure;

import com.mda.lesson.tokenprovider.config.TokenProperties;
import com.mda.lesson.tokenprovider.context.ClientAliasResolver;
import com.mda.lesson.tokenprovider.technical.AuthWebClientFilter;
import com.mda.lesson.tokenprovider.technical.ReactiveTechnicalTokenProvider;
import com.mda.lesson.tokenprovider.technical.TechTokenServiceWebClientImpl;
import com.mda.lesson.tokenprovider.technical.TokenProviderMetrics;
import com.mda.lesson.tokenprovider.technical.WebClientTokenClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.reactive.function.client.WebClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Clock;

@AutoConfiguration(after = TokenProviderAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@ConditionalOnClass(WebClient.class)
@Conditional(TokenServiceUrlCondition.class)
@EnableConfigurationProperties(TokenProperties.class)
public class TokenWebClientAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public WebClientTokenClient webClientTokenClient(TokenProperties properties) {
        return new WebClientTokenClient(properties);
    }

    @Bean
    @ConditionalOnMissingBean(ReactiveTechnicalTokenProvider.class)
    public ReactiveTechnicalTokenProvider reactiveTechnicalTokenProvider(
            WebClientTokenClient tokenClient,
            TokenProperties properties,
            ClientAliasResolver aliasResolver,
            ObjectProvider<Clock> clockProvider,
            ObjectProvider<TokenProviderMetrics> metricsProvider
    ) {
        return new TechTokenServiceWebClientImpl(
                tokenClient,
                properties,
                aliasResolver,
                clockProvider.getIfAvailable(Clock::systemUTC),
                metricsProvider.getIfAvailable(TokenProviderMetrics::noop));
    }

    @Bean
    @ConditionalOnMissingBean
    public AuthWebClientFilter authWebClientFilter(ReactiveTechnicalTokenProvider tokenProvider) {
        return new AuthWebClientFilter(tokenProvider);
    }

    @Bean
    @ConditionalOnMissingBean(name = "tokenProviderWebClientCustomizer")
    public WebClientCustomizer tokenProviderWebClientCustomizer(AuthWebClientFilter filter) {
        return builder -> builder.filter(filter);
    }
}
