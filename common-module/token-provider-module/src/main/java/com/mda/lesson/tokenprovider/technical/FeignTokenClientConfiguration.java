package com.mda.lesson.tokenprovider.technical;

import feign.Logger;
import feign.Request;
import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

import java.net.URI;
import java.util.concurrent.TimeUnit;

public class FeignTokenClientConfiguration {

    @Bean
    public RequestInterceptor tokenProviderTargetInterceptor(
            @Value("${token.provider.url-token-service:${token.provider.urlTokenService}}") String baseUrl
    ) {
        URI tokenUri = TokenServiceUri.buildTokenUri(baseUrl);
        return template -> template.target(tokenUri.toString());
    }

    @Bean
    public Request.Options tokenProviderFeignOptions(
            @Value("${token.provider.connect-timeout-ms:${token.provider.connectTimeoutMs:2000}}") long connectTimeoutMs,
            @Value("${token.provider.read-timeout-ms:${token.provider.readTimeoutMs:5000}}") long readTimeoutMs
    ) {
        return new Request.Options(connectTimeoutMs, TimeUnit.MILLISECONDS,
                readTimeoutMs, TimeUnit.MILLISECONDS, true);
    }

    @Bean
    public Logger.Level tokenProviderFeignLoggerLevel() {
        return Logger.Level.NONE;
    }
}
