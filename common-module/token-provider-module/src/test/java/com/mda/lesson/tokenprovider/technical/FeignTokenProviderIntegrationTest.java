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
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        classes = FeignTokenProviderIntegrationTest.App.class,
        properties = {
                "token.provider.max-retries=2",
                "token.provider.retry-backoff-ms=1",
                "token.provider.read-timeout-ms=600"
        }
)
class FeignTokenProviderIntegrationTest {

    private static final Instant BASE_TIME = Instant.parse("2026-01-01T00:00:00Z");
    private static final TokenServiceStub TOKEN_SERVICE = new TokenServiceStub();

    @Autowired
    private TechnicalTokenProvider provider;

    @Autowired
    private MutableClock clock;

    @Autowired
    private ExternalCaller caller;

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
        String first = provider.getToken("cached");
        assertThat(first).isEqualTo("token-cached-client-1");
        assertThat(provider.getToken("cached")).isEqualTo(first);
        assertThat(TOKEN_SERVICE.tokenCount("cached-client")).isEqualTo(1);

        clock.advance(Duration.ofSeconds(239));
        assertThat(provider.getToken("cached")).isEqualTo(first);
        assertThat(TOKEN_SERVICE.tokenCount("cached-client")).isEqualTo(1);

        clock.advance(Duration.ofSeconds(1));
        assertThat(provider.getToken("cached")).isEqualTo("token-cached-client-2");
        assertThat(TOKEN_SERVICE.tokenCount("cached-client")).isEqualTo(2);
    }

    @Test
    void shortLivedTokenUsesHalfLifetimeAsSafetyMargin() {
        String first = provider.getToken("short-ttl");
        assertThat(first).isEqualTo("token-short-ttl-client-1");
        clock.advance(Duration.ofSeconds(29));
        assertThat(provider.getToken("short-ttl")).isEqualTo(first);
        clock.advance(Duration.ofSeconds(1));
        assertThat(provider.getToken("short-ttl")).isEqualTo("token-short-ttl-client-2");
    }

    @Test
    void concurrentCallsShareSingleTokenLoad() throws Exception {
        int threads = 8;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<String>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await(5, TimeUnit.SECONDS);
                    return provider.getToken("single-flight");
                }));
            }
            ready.await(5, TimeUnit.SECONDS);
            start.countDown();
            for (Future<String> future : futures) {
                assertThat(future.get(10, TimeUnit.SECONDS)).isEqualTo("token-single-flight-client-1");
            }
        } finally {
            executor.shutdownNow();
        }
        assertThat(TOKEN_SERVICE.tokenCount("single-flight-client")).isEqualTo(1);
    }

    @Test
    void retriesOnlyTransientServerErrorsAndValidatesResponse() {
        String token = provider.getToken("retry-ok");
        assertThat(token).isEqualTo("token-retry-ok-client-2");
        assertThat(TOKEN_SERVICE.tokenCount("retry-ok-client")).isEqualTo(2);

        assertThatThrownBy(() -> provider.getToken("retry-fail"))
                .isInstanceOf(TokenProviderException.class);
        assertThat(TOKEN_SERVICE.tokenCount("retry-fail-client")).isEqualTo(3);

        assertThatThrownBy(() -> provider.getToken("fatal-4xx"))
                .isInstanceOf(TokenProviderException.class);
        assertThat(TOKEN_SERVICE.tokenCount("fatal-4xx-client")).isEqualTo(1);

        assertThatThrownBy(() -> provider.getToken("bad-response"))
                .isInstanceOf(TokenProviderException.class)
                .hasMessageContaining("access_token");
        assertThat(TOKEN_SERVICE.tokenCount("bad-response-client")).isEqualTo(1);

        assertThatThrownBy(() -> provider.getToken("empty-response"))
                .isInstanceOf(TokenProviderException.class)
                .hasMessageMatching("(?i).*empty.*");
        assertThat(TOKEN_SERVICE.tokenCount("empty-response-client")).isEqualTo(1);
    }

    @Test
    void timeoutIsRetriedBoundedAndFailsWithTypedException() {
        assertThatThrownBy(() -> provider.getToken("timeout"))
                .isInstanceOf(TokenProviderException.class);
        assertThat(TOKEN_SERVICE.tokenCount("timeout-client")).isEqualTo(3);
    }

    @Test
    void interceptorAddsTokenAndDoesNotOverwriteExistingAuthorization() {
        assertThat(caller.callHello()).isEqualTo("hello");
        assertThat(caller.callHello()).isEqualTo("hello");
        assertThat(TOKEN_SERVICE.tokenCount("call-target-client")).isEqualTo(1);
        assertThat(TOKEN_SERVICE.lastHelloAuthorization())
                .isEqualTo("Bearer token-call-target-client-1");

        assertThat(caller.callWithExistingAuthorization("Bearer manual-token")).isEqualTo("ok");
        assertThat(TOKEN_SERVICE.lastWithAuthAuthorization()).isEqualTo("Bearer manual-token");
        assertThat(TOKEN_SERVICE.tokenCount("existing-auth-client")).isZero();

        assertThat(caller.callWithoutContext()).isEqualTo("hello");
        assertThat(TOKEN_SERVICE.lastHelloAuthorization()).isNull();
    }

    @Test
    void downstream401WithCallerAuthorizationIsNotRetriedWithTechnicalToken() {
        assertThatThrownBy(() -> caller.callWithExistingAuthorizationExpecting401("Bearer manual-token"))
                .isInstanceOf(feign.FeignException.class)
                .satisfies(ex -> assertThat(((feign.FeignException) ex).status()).isEqualTo(401));
        assertThat(TOKEN_SERVICE.withAuthUnauthorizedAuthorizations()).containsExactly("Bearer manual-token");
        assertThat(TOKEN_SERVICE.tokenCount("existing-auth-client")).isZero();
    }

    @Test
    void downstream401InvalidatesCacheAndRetriesOnceWithFreshToken() {
        assertThat(caller.callUnauthorizedOnce()).isEqualTo("recovered");
        assertThat(TOKEN_SERVICE.tokenCount("downstream-401-client")).isEqualTo(2);
        assertThat(TOKEN_SERVICE.unauthorizedOnceAuthorizations()).containsExactly(
                "Bearer token-downstream-401-client-1",
                "Bearer token-downstream-401-client-2");
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @EnableFeignClients(clients = TargetClient.class)
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    @Import(ExternalCaller.class)
    static class App {

        @Bean
        MutableClock clock() {
            return new MutableClock(BASE_TIME);
        }
    }

    @FeignClient(name = "target-service", contextId = "targetService", url = "${test.target.url}")
    interface TargetClient {

        @GetMapping("/hello")
        String hello();

        @GetMapping("/with-auth")
        String withAuth(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization);

        @GetMapping("/with-auth-unauthorized")
        String withAuthUnauthorized(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization);

        @GetMapping("/unauthorized-once")
        String unauthorizedOnce();
    }

    static class ExternalCaller {

        private final TargetClient targetClient;

        ExternalCaller(TargetClient targetClient) {
            this.targetClient = targetClient;
        }

        @WithClient("call-target")
        public String callHello() {
            return targetClient.hello();
        }

        @WithClient("existing-auth")
        public String callWithExistingAuthorization(String authorization) {
            return targetClient.withAuth(authorization);
        }

        @WithClient("existing-auth")
        public String callWithExistingAuthorizationExpecting401(String authorization) {
            return targetClient.withAuthUnauthorized(authorization);
        }

        @WithClient("downstream-401")
        public String callUnauthorizedOnce() {
            return targetClient.unauthorizedOnce();
        }

        public String callWithoutContext() {
            return targetClient.hello();
        }
    }
}
