package com.mda.lesson.tokenprovider.technical;

import com.mda.lesson.tokenprovider.annotation.WithClient;
import com.mda.lesson.tokenprovider.support.MutableClock;
import com.mda.lesson.tokenprovider.support.TokenServiceStub;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        classes = ReactiveTokenProviderIntegrationTest.App.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.main.web-application-type=reactive",
                "token.provider.max-retries=2",
                "token.provider.retry-backoff-ms=1",
                "token.provider.read-timeout-ms=600"
        }
)
class ReactiveTokenProviderIntegrationTest {

    private static final Instant BASE_TIME = Instant.parse("2026-01-01T00:00:00Z");
    private static final TokenServiceStub TOKEN_SERVICE = new TokenServiceStub();

    @Autowired
    private ReactiveTechnicalTokenProvider provider;

    @Autowired
    private MutableClock clock;

    @Autowired
    private ReactiveCaller caller;

    @AfterAll
    static void shutdown() {
        TOKEN_SERVICE.stop();
    }

    @BeforeEach
    void reset() {
        clock.set(BASE_TIME);
        TOKEN_SERVICE.reset();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("token.provider.url-token-service", TOKEN_SERVICE::baseUrl);
        registry.add("test.target.url", TOKEN_SERVICE::baseUrl);
        registry.add("token.provider.clients.call-target.client-id", () -> "call-target-client");
        registry.add("token.provider.clients.call-target.client-secret", () -> "secret");
        registry.add("token.provider.clients.existing-auth.client-id", () -> "existing-auth-client");
        registry.add("token.provider.clients.existing-auth.client-secret", () -> "secret");
        registry.add("token.provider.clients.downstream-401.client-id", () -> "downstream-401-client");
        registry.add("token.provider.clients.downstream-401.client-secret", () -> "secret");
        registry.add("token.provider.clients.cached.client-id", () -> "cached-client");
        registry.add("token.provider.clients.cached.client-secret", () -> "secret");
        registry.add("token.provider.clients.short-ttl.client-id", () -> "short-ttl-client");
        registry.add("token.provider.clients.short-ttl.client-secret", () -> "secret");
        registry.add("token.provider.clients.retry-ok.client-id", () -> "retry-ok-client");
        registry.add("token.provider.clients.retry-ok.client-secret", () -> "secret");
        registry.add("token.provider.clients.retry-fail.client-id", () -> "retry-fail-client");
        registry.add("token.provider.clients.retry-fail.client-secret", () -> "secret");
        registry.add("token.provider.clients.fatal-4xx.client-id", () -> "fatal-4xx-client");
        registry.add("token.provider.clients.fatal-4xx.client-secret", () -> "secret");
        registry.add("token.provider.clients.bad-response.client-id", () -> "bad-response-client");
        registry.add("token.provider.clients.bad-response.client-secret", () -> "secret");
        registry.add("token.provider.clients.single-flight.client-id", () -> "single-flight-client");
        registry.add("token.provider.clients.single-flight.client-secret", () -> "secret");
        registry.add("token.provider.clients.timeout.client-id", () -> "timeout-client");
        registry.add("token.provider.clients.timeout.client-secret", () -> "secret");
        registry.add("token.provider.clients.empty-response.client-id", () -> "empty-response-client");
        registry.add("token.provider.clients.empty-response.client-secret", () -> "secret");
    }

    @Test
    void tokenIsCachedUntilConfiguredTtlExpires() {
        String first = provider.getToken("cached").block();
        assertThat(first).isEqualTo("token-cached-client-1");
        assertThat(provider.getToken("cached").block()).isEqualTo(first);
        assertThat(TOKEN_SERVICE.tokenCount("cached-client")).isEqualTo(1);

        clock.advance(Duration.ofSeconds(239));
        assertThat(provider.getToken("cached").block()).isEqualTo(first);
        assertThat(TOKEN_SERVICE.tokenCount("cached-client")).isEqualTo(1);

        clock.advance(Duration.ofSeconds(1));
        assertThat(provider.getToken("cached").block()).isEqualTo("token-cached-client-2");
        assertThat(TOKEN_SERVICE.tokenCount("cached-client")).isEqualTo(2);
    }

    @Test
    void shortLivedTokenUsesHalfLifetimeAsSafetyMargin() {
        String first = provider.getToken("short-ttl").block();
        assertThat(first).isEqualTo("token-short-ttl-client-1");
        clock.advance(Duration.ofSeconds(29));
        assertThat(provider.getToken("short-ttl").block()).isEqualTo(first);
        clock.advance(Duration.ofSeconds(1));
        assertThat(provider.getToken("short-ttl").block()).isEqualTo("token-short-ttl-client-2");
    }

    @Test
    void concurrentCallsShareSingleTokenLoad() {
        List<String> tokens = Flux.range(0, 8)
                .flatMap(index -> provider.getToken("single-flight"))
                .collectList()
                .block(Duration.ofSeconds(10));
        assertThat(tokens).hasSize(8).containsOnly("token-single-flight-client-1");
        assertThat(TOKEN_SERVICE.tokenCount("single-flight-client")).isEqualTo(1);
    }

    @Test
    void retriesOnlyTransientServerErrorsAndValidatesResponse() {
        assertThat(provider.getToken("retry-ok").block()).isEqualTo("token-retry-ok-client-2");
        assertThat(TOKEN_SERVICE.tokenCount("retry-ok-client")).isEqualTo(2);

        assertThatThrownBy(() -> provider.getToken("retry-fail").block())
                .isInstanceOf(TokenProviderException.class);
        assertThat(TOKEN_SERVICE.tokenCount("retry-fail-client")).isEqualTo(3);

        assertThatThrownBy(() -> provider.getToken("fatal-4xx").block())
                .isInstanceOf(TokenProviderException.class);
        assertThat(TOKEN_SERVICE.tokenCount("fatal-4xx-client")).isEqualTo(1);

        assertThatThrownBy(() -> provider.getToken("bad-response").block())
                .isInstanceOf(TokenProviderException.class)
                .hasMessageContaining("access_token");
        assertThat(TOKEN_SERVICE.tokenCount("bad-response-client")).isEqualTo(1);

        assertThatThrownBy(() -> provider.getToken("empty-response").block())
                .isInstanceOf(TokenProviderException.class)
                .hasMessageMatching("(?i).*empty.*");
        assertThat(TOKEN_SERVICE.tokenCount("empty-response-client")).isEqualTo(1);
    }

    @Test
    void timeoutIsRetriedBoundedAndFailsWithTypedException() {
        assertThatThrownBy(() -> provider.getToken("timeout").block())
                .isInstanceOf(TokenProviderException.class);
        assertThat(TOKEN_SERVICE.tokenCount("timeout-client")).isEqualTo(3);
    }

    @Test
    void filterAddsTokenFromReactorContextAndDoesNotOverwriteExistingAuthorization() {
        assertThat(caller.callHello().block()).isEqualTo("hello");
        assertThat(caller.callHello().block()).isEqualTo("hello");
        assertThat(TOKEN_SERVICE.tokenCount("call-target-client")).isEqualTo(1);
        assertThat(TOKEN_SERVICE.lastHelloAuthorization())
                .isEqualTo("Bearer token-call-target-client-1");

        assertThat(caller.callWithExistingAuthorization().block()).isEqualTo("ok");
        assertThat(TOKEN_SERVICE.lastWithAuthAuthorization()).isEqualTo("Bearer manual-token");
        assertThat(TOKEN_SERVICE.tokenCount("existing-auth-client")).isZero();

        assertThat(caller.callWithoutContext().block()).isEqualTo("hello");
        assertThat(TOKEN_SERVICE.lastHelloAuthorization()).isNull();
    }

    @Test
    void downstream401WithCallerAuthorizationIsNotRetriedWithTechnicalToken() {
        assertThatThrownBy(() -> caller.callWithExistingAuthorizationExpecting401().block())
                .isInstanceOf(org.springframework.web.reactive.function.client.WebClientResponseException.class)
                .satisfies(ex -> assertThat(
                        ((org.springframework.web.reactive.function.client.WebClientResponseException) ex)
                                .getStatusCode().value()).isEqualTo(401));
        assertThat(TOKEN_SERVICE.withAuthUnauthorizedAuthorizations()).containsExactly("Bearer manual-token");
        assertThat(TOKEN_SERVICE.tokenCount("existing-auth-client")).isZero();
    }

    @Test
    void downstream401InvalidatesCacheAndRetriesOnceWithFreshToken() {
        assertThat(caller.callUnauthorizedOnce().block()).isEqualTo("recovered");
        assertThat(TOKEN_SERVICE.tokenCount("downstream-401-client")).isEqualTo(2);
        assertThat(TOKEN_SERVICE.unauthorizedOnceAuthorizations()).containsExactly(
                "Bearer token-downstream-401-client-1",
                "Bearer token-downstream-401-client-2");
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    @Import(ReactiveCaller.class)
    static class App {

        @Bean
        MutableClock clock() {
            return new MutableClock(BASE_TIME);
        }

        @Bean
        WebClient targetWebClient(
                WebClient.Builder builder,
                @org.springframework.beans.factory.annotation.Value("${test.target.url}") String baseUrl
        ) {
            return builder.baseUrl(baseUrl).build();
        }
    }

    static class ReactiveCaller {

        private final WebClient webClient;

        ReactiveCaller(WebClient targetWebClient) {
            this.webClient = targetWebClient;
        }

        @WithClient("call-target")
        public Mono<String> callHello() {
            return webClient.get().uri("/hello").retrieve().bodyToMono(String.class);
        }

        @WithClient("existing-auth")
        public Mono<String> callWithExistingAuthorization() {
            return webClient.get()
                    .uri("/with-auth")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer manual-token")
                    .retrieve()
                    .bodyToMono(String.class);
        }

        @WithClient("existing-auth")
        public Mono<String> callWithExistingAuthorizationExpecting401() {
            return webClient.get()
                    .uri("/with-auth-unauthorized")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer manual-token")
                    .retrieve()
                    .bodyToMono(String.class);
        }

        @WithClient("downstream-401")
        public Mono<String> callUnauthorizedOnce() {
            return webClient.get().uri("/unauthorized-once").retrieve().bodyToMono(String.class);
        }

        public Mono<String> callWithoutContext() {
            return webClient.get().uri("/hello").retrieve().bodyToMono(String.class);
        }
    }
}
