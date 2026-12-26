package com.mda.lesson.tokenprovider.security;

import com.mda.lesson.tokenprovider.support.JwtTestSupport;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import static org.hamcrest.Matchers.containsString;

@SpringBootTest(
        classes = ReactiveSecurityTest.App.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.main.web-application-type=reactive"
)
class ReactiveSecurityTest {

    private static final MockWebServer JWKS_SERVER = startJwksServer();

    @LocalServerPort
    private int port;

    @AfterAll
    static void stopServer() throws Exception {
        JWKS_SERVER.shutdown();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("security.token.enabled", () -> "true");
        registry.add("security.token.publicPaths[0]", () -> "/public");
        registry.add("security.token.roleMappings[0].path", () -> "/admin/**");
        registry.add("security.token.roleMappings[0].role", () -> "ROLE_admin");
        registry.add("security.token.realms.realm1.issuer", () -> "http://issuer.test/realms/test/");
        registry.add("security.token.realms.realm1.jwk-set-uri", () -> JWKS_SERVER.url("/certs").toString());
        registry.add("security.token.realms.realm1.audience", () -> "account");
        registry.add("security.token.realms.realm1.client-id", () -> "service-a");
    }

    @Test
    void missingTokenReturnsUnauthorizedJsonContractWithWwwAuthenticate() {
        client().get().uri("/secured")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().value(HttpHeaders.WWW_AUTHENTICATE, containsString("Bearer"))
                .expectBody()
                .jsonPath("$.timestamp").exists()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.error").isEqualTo("Unauthorized")
                .jsonPath("$.message").isEqualTo("Unauthorized")
                .jsonPath("$.path").isEqualTo("/secured")
                .jsonPath("$.fieldErrors").isArray();
    }

    @Test
    void validTokenWithRealmRoleAndTrailingSlashIssuerIsAccepted() {
        String token = JwtTestSupport.token()
                .issuer("http://issuer.test/realms/test")
                .audience("account")
                .azp("service-a")
                .realmRoles("admin")
                .build();
        client().get().uri("/admin/ping")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void roleFromResourceAccessClaimIsAccepted() {
        String token = JwtTestSupport.token()
                .issuer("http://issuer.test/realms/test")
                .audience("account")
                .azp("service-a")
                .resourceRoles("another-client", "admin")
                .build();
        client().get().uri("/admin/ping")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void realmAccessRoleWithTrailingSlashIssuerIsAcceptedForNonAdminPath() {
        String token = JwtTestSupport.token()
                .issuer("http://issuer.test/realms/test/")
                .audience("account")
                .azp("service-a")
                .realmRoles("user")
                .build();
        client().get().uri("/secured")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void missingRoleReturnsForbiddenJsonContract() {
        String token = JwtTestSupport.token()
                .issuer("http://issuer.test/realms/test")
                .audience("account")
                .azp("service-a")
                .realmRoles("user")
                .build();
        client().get().uri("/admin/ping")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.error").isEqualTo("Forbidden")
                .jsonPath("$.message").isEqualTo("Forbidden")
                .jsonPath("$.path").isEqualTo("/admin/ping")
                .jsonPath("$.fieldErrors").isArray();
    }

    @Test
    void publicPathIsAccessibleWithoutTokenButRejectsInvalidAuthorization() {
        client().get().uri("/public")
                .exchange()
                .expectStatus().isOk();
        client().get().uri("/public")
                .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.path").isEqualTo("/public");
    }

    @Test
    void wrongAudienceIsRejected() {
        String token = JwtTestSupport.token()
                .issuer("http://issuer.test/realms/test")
                .audience("other-audience")
                .azp("service-a")
                .build();
        client().get().uri("/secured")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isUnauthorized();
    }

    private WebTestClient client() {
        return WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    private static MockWebServer startJwksServer() {
        try {
            MockWebServer server = new MockWebServer();
            server.setDispatcher(new Dispatcher() {
                @Override
                public MockResponse dispatch(RecordedRequest request) {
                    if (request.getPath() != null && request.getPath().startsWith("/certs")) {
                        return new MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "application/json")
                                .setBody(JwtTestSupport.jwksJson());
                    }
                    return new MockResponse().setResponseCode(404);
                }
            });
            server.start();
            return server;
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import(TestController.class)
    static class App {
    }

    @RestController
    static class TestController {

        @GetMapping("/public")
        public Mono<String> publicEndpoint() {
            return Mono.just("public");
        }

        @GetMapping("/secured")
        public Mono<String> secured() {
            return Mono.just("secured");
        }

        @GetMapping("/admin/ping")
        public Mono<String> admin() {
            return Mono.just("admin");
        }
    }
}
