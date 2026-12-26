package com.mda.lesson.tokenprovider.autoconfigure;

import com.mda.lesson.tokenprovider.config.TokenValidationProperties;
import com.mda.lesson.tokenprovider.context.AuthContextAspect;
import com.mda.lesson.tokenprovider.context.ClientAliasResolver;
import com.mda.lesson.tokenprovider.error.CustomServletAccessDeniedHandler;
import com.mda.lesson.tokenprovider.error.CustomServletAuthenticationEntryPoint;
import com.mda.lesson.tokenprovider.flux.ReactiveAuthContextAspect;
import com.mda.lesson.tokenprovider.technical.AuthFeignInterceptor;
import com.mda.lesson.tokenprovider.technical.AuthWebClientFilter;
import com.mda.lesson.tokenprovider.technical.FeignTokenClient;
import com.mda.lesson.tokenprovider.technical.ReactiveTechnicalTokenProvider;
import com.mda.lesson.tokenprovider.technical.TechnicalTokenProvider;
import com.mda.lesson.tokenprovider.technical.TokenProviderMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.ReactiveWebApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.cloud.openfeign.FeignAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.web.SecurityFilterChain;

import static org.assertj.core.api.Assertions.assertThat;

class AutoConfigurationTest {

    private final ApplicationContextRunner applicationRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    TokenProviderAutoConfiguration.class,
                    TokenProviderMetricsAutoConfiguration.class));

    private final WebApplicationContextRunner webRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    TokenProviderAutoConfiguration.class,
                    TokenProviderAspectAutoConfiguration.class,
                    TokenServletAutoConfiguration.class,
                    ApiServletSecurityAutoConfiguration.class,
                    SecurityAutoConfiguration.class));

    private final ReactiveWebApplicationContextRunner reactiveRunner = new ReactiveWebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    TokenProviderAutoConfiguration.class,
                    TokenProviderAspectAutoConfiguration.class,
                    TokenReactiveAutoConfiguration.class,
                    ApiReactiveSecurityAutoConfiguration.class));

    @Test
    void disabledInboundStartsWithoutRealmsAndUsesEmptyDefaults() {
        webRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(ClientAliasResolver.class);
            assertThat(context).doesNotHaveBean(CustomServletAuthenticationEntryPoint.class);
            TokenValidationProperties properties = context.getBean(TokenValidationProperties.class);
            assertThat(properties.isEnabled()).isFalse();
            assertThat(properties.getRealms()).isEmpty();
            assertThat(properties.getPublicPaths()).isEmpty();
            assertThat(properties.getRoleMappings()).isEmpty();
        });
    }

    @Test
    void enabledInboundWithoutRealmsFailsFastWithClearMessage() {
        webRunner.withPropertyValues("security.token.enabled=true").run(context -> {
            assertThat(context).hasFailed();
            assertThat(rootCause(context.getStartupFailure()))
                    .hasMessageContaining("requires at least one configured realm");
        });
    }

    @Test
    void enabledInboundRejectsMissingJwkSetUriDuplicateIssuerAndIncompleteRoleMapping() {
        webRunner
                .withPropertyValues(
                        "security.token.enabled=true",
                        "security.token.realms.realm1.issuer=http://issuer.test/realms/test"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(rootCause(context.getStartupFailure()))
                            .hasMessageContaining("jwk-set-uri must not be blank");
                });

        webRunner
                .withPropertyValues(
                        "security.token.enabled=true",
                        "security.token.realms.realm1.issuer=http://issuer.test/realms/test",
                        "security.token.realms.realm1.jwk-set-uri=http://localhost:1/certs",
                        "security.token.realms.realm2.issuer=http://issuer.test/realms/test/",
                        "security.token.realms.realm2.jwk-set-uri=http://localhost:1/certs"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(rootCause(context.getStartupFailure()))
                            .hasMessageContaining("duplicates issuer after normalization");
                });

        webRunner
                .withPropertyValues(
                        "security.token.enabled=true",
                        "security.token.realms.realm1.issuer=http://issuer.test/realms/test",
                        "security.token.realms.realm1.jwk-set-uri=http://localhost:1/certs",
                        "security.token.roleMappings[0].path=/admin/**"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(rootCause(context.getStartupFailure()))
                            .hasMessageContaining("require non-blank path and role");
                });
    }

    @Test
    void enabledInboundWithRealmCreatesSecurityBeansAndChain() {
        webRunner
                .withPropertyValues(
                        "security.token.enabled=true",
                        "security.token.realms.realm1.issuer=http://issuer.test/realms/test",
                        "security.token.realms.realm1.jwk-set-uri=http://localhost:1/certs"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(CustomServletAuthenticationEntryPoint.class);
                    assertThat(context).hasSingleBean(CustomServletAccessDeniedHandler.class);
                    assertThat(context).hasBean("customAuthenticationManagerResolver");
                    assertThat(context).hasBean("securityFilterChain");
                });
    }

    @Test
    void customSecurityFilterChainOverridesModuleChain() {
        webRunner
                .withUserConfiguration(CustomChainConfig.class)
                .withPropertyValues(
                        "security.token.enabled=true",
                        "security.token.realms.realm1.issuer=http://issuer.test/realms/test",
                        "security.token.realms.realm1.jwk-set-uri=http://localhost:1/certs"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBeanNamesForType(SecurityFilterChain.class))
                            .containsExactly("customSecurityFilterChain");
                });
    }

    @Test
    void disabledReactiveInboundStartsWithoutRealms() {
        reactiveRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).doesNotHaveBean("customReactiveAuthenticationManagerResolver");
            assertThat(context).doesNotHaveBean("springSecurityWebFilterChain");
        });
    }

    @Test
    void enabledReactiveInboundWithRealmCreatesResolverAndChain() {
        reactiveRunner
                .withPropertyValues(
                        "security.token.enabled=true",
                        "security.token.realms.realm1.issuer=http://issuer.test/realms/test",
                        "security.token.realms.realm1.jwk-set-uri=http://localhost:1/certs"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasBean("customReactiveAuthenticationManagerResolver");
                    assertThat(context).hasBean("springSecurityWebFilterChain");
                });
    }

    @Test
    void customReactiveSecurityWebFilterChainOverridesModuleChain() {
        reactiveRunner
                .withUserConfiguration(CustomReactiveChainConfig.class)
                .withPropertyValues(
                        "security.token.enabled=true",
                        "security.token.realms.realm1.issuer=http://issuer.test/realms/test",
                        "security.token.realms.realm1.jwk-set-uri=http://localhost:1/certs"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBeanNamesForType(
                            org.springframework.security.web.server.SecurityWebFilterChain.class))
                            .containsExactly("customReactiveSecurityWebFilterChain");
                });
    }

    @Test
    void aspectBeansRegisteredPerWebApplicationType() {
        webRunner.run(context -> {
            assertThat(context).hasSingleBean(AuthContextAspect.class);
            assertThat(context).doesNotHaveBean(ReactiveAuthContextAspect.class);
        });
        reactiveRunner.run(context -> {
            assertThat(context).hasSingleBean(ReactiveAuthContextAspect.class);
            assertThat(context).doesNotHaveBean(AuthContextAspect.class);
        });
    }

    @Test
    void metricsUseMeterRegistryWhenAvailableAndNoOpWhenAbsent() {
        applicationRunner.run(context -> {
            assertThat(context).hasSingleBean(TokenProviderMetrics.class);
            assertThat(context.getBean(TokenProviderMetrics.class)).isSameAs(TokenProviderMetrics.noop());
        });
        applicationRunner.withBean(SimpleMeterRegistry.class, SimpleMeterRegistry::new).run(context -> {
            assertThat(context).hasSingleBean(TokenProviderMetrics.class);
            assertThat(context.getBean(TokenProviderMetrics.class)).isNotSameAs(TokenProviderMetrics.noop());
        });
    }

    @Test
    void feignOutboundAutoConfigurationCreatesContractBeansAndRegistersTokenClient() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        TokenProviderAutoConfiguration.class,
                        FeignAutoConfiguration.class,
                        TokenFeignAutoConfiguration.class))
                .withPropertyValues("token.provider.url-token-service=http://localhost:1234")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(FeignTokenClient.class);
                    assertThat(context).hasSingleBean(TechnicalTokenProvider.class);
                    assertThat(context).hasSingleBean(AuthFeignInterceptor.class);
                });
    }

    @Test
    void feignOutboundAutoConfigurationSupportsLegacyCamelCaseUrlProperty() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        TokenProviderAutoConfiguration.class,
                        FeignAutoConfiguration.class,
                        TokenFeignAutoConfiguration.class))
                .withPropertyValues("token.provider.urlTokenService=http://localhost:1234")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(FeignTokenClient.class);
                    assertThat(context).hasSingleBean(TechnicalTokenProvider.class);
                });
    }

    @Test
    void feignOutboundAutoConfigurationWorksWithParentFeignLoggerLevel() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        TokenProviderAutoConfiguration.class,
                        FeignAutoConfiguration.class,
                        TokenFeignAutoConfiguration.class))
                .withUserConfiguration(ParentFeignConfig.class)
                .withPropertyValues("token.provider.url-token-service=http://localhost:1234")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(TechnicalTokenProvider.class);
                });
    }

    @Test
    void optionalIntegrationsAreSkippedWhenTheirClassesAreAbsent() {
        new WebApplicationContextRunner()
                .withClassLoader(new FilteredClassLoader(feign.Feign.class,
                        io.micrometer.core.instrument.MeterRegistry.class))
                .withConfiguration(AutoConfigurations.of(
                        TokenProviderAutoConfiguration.class,
                        TokenProviderMetricsAutoConfiguration.class,
                        TokenFeignAutoConfiguration.class))
                .withPropertyValues("token.provider.url-token-service=http://localhost:1234")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(TechnicalTokenProvider.class);
                    assertThat(context).doesNotHaveBean(TokenProviderMetrics.class);
                });

        new ReactiveWebApplicationContextRunner()
                .withClassLoader(new FilteredClassLoader(
                        org.springframework.web.reactive.function.client.WebClient.class))
                .withConfiguration(AutoConfigurations.of(
                        TokenProviderAutoConfiguration.class,
                        TokenWebClientAutoConfiguration.class))
                .withPropertyValues("token.provider.url-token-service=http://localhost:1234")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(ReactiveTechnicalTokenProvider.class);
                });
    }

    @Test
    void outboundAutoConfigurationRejectsInvalidTokenServiceUrlOnBothTransports() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        TokenProviderAutoConfiguration.class,
                        FeignAutoConfiguration.class,
                        TokenFeignAutoConfiguration.class))
                .withPropertyValues("token.provider.url-token-service=ftp://localhost:1234")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(rootCause(context.getStartupFailure()))
                            .hasMessageContaining("absolute http(s) URL");
                });

        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        TokenProviderAutoConfiguration.class,
                        FeignAutoConfiguration.class,
                        TokenFeignAutoConfiguration.class))
                .withPropertyValues("token.provider.url-token-service=http://user:pass@localhost:1234")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(rootCause(context.getStartupFailure()))
                            .hasMessageContaining("must not contain user info");
                });

        new ReactiveWebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        TokenProviderAutoConfiguration.class,
                        TokenWebClientAutoConfiguration.class))
                .withPropertyValues("token.provider.url-token-service=ftp://localhost:1234")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(rootCause(context.getStartupFailure()))
                            .hasMessageContaining("absolute http(s) URL");
                });
    }

    @Test
    void webClientOutboundAutoConfigurationCreatesContractBeans() {
        new ReactiveWebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        TokenProviderAutoConfiguration.class,
                        TokenWebClientAutoConfiguration.class))
                .withPropertyValues("token.provider.url-token-service=http://localhost:1234")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(ReactiveTechnicalTokenProvider.class);
                    assertThat(context).hasSingleBean(AuthWebClientFilter.class);
                });
    }

    private static Throwable rootCause(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }

    @Configuration(proxyBeanMethods = false)
    static class ParentFeignConfig {

        @Bean
        feign.Logger.Level feignLoggerLevel() {
            return feign.Logger.Level.FULL;
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomChainConfig {

        @Bean
        SecurityFilterChain customSecurityFilterChain() {
            return Mockito.mock(SecurityFilterChain.class);
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomReactiveChainConfig {

        @Bean
        org.springframework.security.web.server.SecurityWebFilterChain customReactiveSecurityWebFilterChain() {
            return Mockito.mock(org.springframework.security.web.server.SecurityWebFilterChain.class);
        }
    }
}
