package com.mda.lesson.person_service;

import com.mda.lesson.person_service.config.AppConfig;
import com.mda.lesson.person_service.rest.ServiceFeignClient;
import com.mda.lesson.person_service.service.ExternalApiService;
import com.mda.lesson.tokenprovider.annotation.WithClient;
import com.mda.lesson.tokenprovider.autoconfigure.TokenProviderAspectAutoConfiguration;
import com.mda.lesson.tokenprovider.autoconfigure.TokenProviderAutoConfiguration;
import com.mda.lesson.tokenprovider.context.AuthContext;
import com.mda.lesson.tokenprovider.context.AuthContextAspect;
import com.mda.lesson.tokenprovider.technical.FeignTokenClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class TokenProviderWiringTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    TokenProviderAutoConfiguration.class,
                    TokenProviderAspectAutoConfiguration.class))
            .withUserConfiguration(WiringConfig.class)
            .withPropertyValues(
                    "token.provider.url-token-service=http://localhost:1234",
                    "token.provider.clients.service-b.client-id=service-b",
                    "token.provider.clients.service-b.client-secret=service-b-secret"
            );

    @Test
    void withClientAliasIsResolvedThroughAutoConfiguredAspect() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(AuthContextAspect.class);
            ExternalApiService service = context.getBean(ExternalApiService.class);
            assertThat(service.res()).isEqualTo("service-b");
            assertThat(AuthContext.currentClient()).isNull();
        });
    }

    @Test
    void manualModuleWiringWasRemovedFromAppConfig() {
        assertThat(Arrays.stream(AppConfig.class.getDeclaredMethods()).map(Method::getName))
                .doesNotContain("authContextAspect");

        EnableFeignClients feignClients = AppConfig.class.getAnnotation(EnableFeignClients.class);
        assertThat(feignClients).isNotNull();
        assertThat(Arrays.asList(feignClients.clients())).doesNotContain(FeignTokenClient.class);
        assertThat(Arrays.asList(feignClients.basePackageClasses())).doesNotContain(FeignTokenClient.class);

        assertThat(AppConfig.class.getAnnotation(ConfigurationPropertiesScan.class)).isNull();
    }

    @Test
    void externalApiServiceUsesCanonicalAlias() throws Exception {
        WithClient withClient = ExternalApiService.class
                .getMethod("res")
                .getAnnotation(WithClient.class);
        assertThat(withClient).isNotNull();
        assertThat(withClient.value()).isEqualTo("service-b");
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    @Import(ExternalApiService.class)
    static class WiringConfig {

        @Bean
        ServiceFeignClient serviceFeignClient() {
            return () -> AuthContext.currentClient();
        }
    }
}
