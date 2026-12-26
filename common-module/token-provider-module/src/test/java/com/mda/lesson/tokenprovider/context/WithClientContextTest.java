package com.mda.lesson.tokenprovider.context;

import com.mda.lesson.tokenprovider.annotation.WithClient;
import com.mda.lesson.tokenprovider.autoconfigure.TokenProviderAspectAutoConfiguration;
import com.mda.lesson.tokenprovider.autoconfigure.TokenProviderAutoConfiguration;
import com.mda.lesson.tokenprovider.technical.TokenProviderException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ReactiveWebApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WithClientContextTest {

    private final WebApplicationContextRunner servletRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    TokenProviderAutoConfiguration.class,
                    TokenProviderAspectAutoConfiguration.class))
            .withUserConfiguration(ServletProbeConfig.class)
            .withPropertyValues(
                    "token.provider.url-token-service=http://localhost:1234",
                    "token.provider.clients.outer.client-id=outer-client",
                    "token.provider.clients.outer.client-secret=outer-secret",
                    "token.provider.clients.inner.client-id=inner-client",
                    "token.provider.clients.inner.client-secret=inner-secret",
                    "token.provider.clients.svc-b.clientId=real-client-id",
                    "token.provider.clients.svc-b.client-secret=secret",
                    "token.provider.clients.ambiguous-one.client-id=same-client",
                    "token.provider.clients.ambiguous-one.client-secret=secret",
                    "token.provider.clients.ambiguous-two.client-id=same-client",
                    "token.provider.clients.ambiguous-two.client-secret=secret"
            );

    private final ReactiveWebApplicationContextRunner reactiveRunner = new ReactiveWebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    TokenProviderAutoConfiguration.class,
                    TokenProviderAspectAutoConfiguration.class))
            .withUserConfiguration(ReactiveProbeConfig.class)
            .withPropertyValues(
                    "token.provider.url-token-service=http://localhost:1234",
                    "token.provider.clients.outer.client-id=outer-client",
                    "token.provider.clients.outer.client-secret=outer-secret",
                    "token.provider.clients.inner.client-id=inner-client",
                    "token.provider.clients.inner.client-secret=inner-secret"
            );

    @Test
    void nestedServletCallsRestorePreviousAlias() {
        servletRunner.run(context -> {
            assertThat(context).hasNotFailed();
            ServletProbe probe = context.getBean(ServletProbe.class);
            assertThat(probe.outerCall()).isEqualTo("outer|inner|outer");
            assertThat(AuthContext.currentClient()).isNull();
        });
    }

    @Test
    void legacyClientIdPlaceholderResolvesToCanonicalAlias() {
        servletRunner.run(context -> {
            assertThat(context).hasNotFailed();
            ServletProbe probe = context.getBean(ServletProbe.class);
            assertThat(probe.legacyCall())
                    .isEqualTo("svc-b|svc-b");
        });
    }

    @Test
    void unknownAndAmbiguousAliasesFailFast() {
        servletRunner.run(context -> {
            assertThat(context).hasNotFailed();
            ServletProbe probe = context.getBean(ServletProbe.class);
            assertThatThrownBy(probe::unknownCall)
                    .isInstanceOf(TokenProviderException.class)
                    .hasMessageContaining("Unknown client alias");
            assertThatThrownBy(probe::ambiguousCall)
                    .isInstanceOf(TokenProviderException.class)
                    .hasMessageContaining("Ambiguous client alias");
        });
    }

    @Test
    void outboundAliasWithoutTokenServiceUrlFailsClosed() {
        WebApplicationContextRunner runnerWithoutUrl = new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        TokenProviderAutoConfiguration.class,
                        TokenProviderAspectAutoConfiguration.class))
                .withUserConfiguration(ServletProbeConfig.class)
                .withPropertyValues(
                        "token.provider.clients.outer.client-id=outer-client",
                        "token.provider.clients.outer.client-secret=outer-secret"
                );
        runnerWithoutUrl.run(context -> {
            assertThat(context).hasNotFailed();
            ServletProbe probe = context.getBean(ServletProbe.class);
            assertThatThrownBy(probe::outerCall)
                    .isInstanceOf(TokenProviderException.class)
                    .hasMessageContaining("must not be blank");
            assertThat(AuthContext.currentClient()).isNull();
        });
    }

    @Test
    void reactiveAspectBindsAliasIntoReactorContextAndRestoresOuterContext() {
        reactiveRunner.run(context -> {
            assertThat(context).hasNotFailed();
            ReactiveProbe probe = context.getBean(ReactiveProbe.class);
            assertThat(probe.outerCall().block()).isEqualTo("inner:outer");
            List<String> values = probe.outerFlux().collectList().block();
            assertThat(values).containsExactly("outer-1:outer", "outer-2:outer");
        });
    }

    @Test
    void reactiveUnknownAliasFailsFast() {
        reactiveRunner.run(context -> {
            assertThat(context).hasNotFailed();
            ReactiveProbe probe = context.getBean(ReactiveProbe.class);
            assertThatThrownBy(probe::unknownCall)
                    .isInstanceOf(TokenProviderException.class)
                    .hasMessageContaining("Unknown client alias");
        });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    static class ServletProbeConfig {

        @Bean
        NestedServletProbe nestedServletProbe() {
            return new NestedServletProbe();
        }

        @Bean
        ServletProbe servletProbe(NestedServletProbe nestedServletProbe) {
            return new ServletProbe(nestedServletProbe);
        }
    }

    static class NestedServletProbe {

        @WithClient("inner")
        public String innerCall() {
            return AuthContext.currentClient();
        }
    }

    static class ServletProbe {

        private final NestedServletProbe nested;

        ServletProbe(NestedServletProbe nested) {
            this.nested = nested;
        }

        @WithClient("outer")
        public String outerCall() {
            String before = AuthContext.currentClient();
            String inner = nested.innerCall();
            String after = AuthContext.currentClient();
            return before + "|" + inner + "|" + after;
        }

        @WithClient("${token.provider.clients.svc-b.clientId}")
        public String legacyCall() {
            return AuthContext.currentClient() + "|" + AuthContext.currentClient();
        }

        @WithClient("unknown")
        public String unknownCall() {
            return "never";
        }

        @WithClient("same-client")
        public String ambiguousCall() {
            return "never";
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    static class ReactiveProbeConfig {

        @Bean
        NestedReactiveProbe nestedReactiveProbe() {
            return new NestedReactiveProbe();
        }

        @Bean
        ReactiveProbe reactiveProbe(NestedReactiveProbe nestedReactiveProbe) {
            return new ReactiveProbe(nestedReactiveProbe);
        }
    }

    static class NestedReactiveProbe {

        @WithClient("inner")
        public Mono<String> innerCall() {
            return Mono.deferContextual(context -> {
                Object value = context.getOrDefault(AuthContext.REACTIVE_CLIENT_KEY, null);
                return Mono.just(String.valueOf(value));
            });
        }
    }

    static class ReactiveProbe {

        private final NestedReactiveProbe nested;

        ReactiveProbe(NestedReactiveProbe nested) {
            this.nested = nested;
        }

        @WithClient("outer")
        public Mono<String> outerCall() {
            return nested.innerCall()
                    .flatMap(inner -> Mono.deferContextual(context -> Mono.just(
                            inner + ":" + context.getOrDefault(AuthContext.REACTIVE_CLIENT_KEY, null))));
        }

        @WithClient("outer")
        public Flux<String> outerFlux() {
            return Flux.deferContextual(context -> Flux.just(
                    "outer-1:" + context.getOrDefault(AuthContext.REACTIVE_CLIENT_KEY, null),
                    "outer-2:" + context.getOrDefault(AuthContext.REACTIVE_CLIENT_KEY, null)));
        }

        @WithClient("unknown")
        public Mono<String> unknownCall() {
            return Mono.just("never");
        }
    }
}
