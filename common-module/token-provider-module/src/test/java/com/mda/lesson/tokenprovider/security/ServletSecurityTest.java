package com.mda.lesson.tokenprovider.security;

import com.mda.lesson.tokenprovider.support.JwtTestSupport;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = ServletSecurityTest.App.class)
@AutoConfigureMockMvc
class ServletSecurityTest {

    private static final MockWebServer JWKS_SERVER = startJwksServer();

    @Autowired
    private MockMvc mockMvc;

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
        registry.add("security.token.roleMappings[1].path", () -> "/client-only/**");
        registry.add("security.token.roleMappings[1].role", () -> "ROLE_service");
        registry.add("security.token.realms.realm1.issuer", () -> "http://issuer.test/realms/test/");
        registry.add("security.token.realms.realm1.jwk-set-uri", () -> JWKS_SERVER.url("/certs").toString());
        registry.add("security.token.realms.realm1.audience", () -> "account");
        registry.add("security.token.realms.realm1.client-id", () -> "service-a");
        registry.add("security.token.realms.realm2.issuer", () -> "http://issuer.test/realms/plain");
        registry.add("security.token.realms.realm2.jwk-set-uri", () -> JWKS_SERVER.url("/certs").toString());
    }

    @Test
    void missingTokenReturnsUnauthorizedJsonContractWithWwwAuthenticate() throws Exception {
        mockMvc.perform(get("/secured"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("Bearer")))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/secured"))
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.exception").doesNotExist())
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void validTokenWithRealmRoleAndTrailingSlashIssuerIsAccepted() throws Exception {
        String token = JwtTestSupport.token()
                .issuer("http://issuer.test/realms/test")
                .audience("account")
                .azp("service-a")
                .realmRoles("admin")
                .build();
        mockMvc.perform(get("/admin/ping").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void roleFromResourceAccessClaimIsAccepted() throws Exception {
        String token = JwtTestSupport.token()
                .issuer("http://issuer.test/realms/test")
                .audience("account")
                .azp("service-a")
                .resourceRoles("another-client", "service")
                .build();
        mockMvc.perform(get("/client-only/ping").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void missingRoleReturnsForbiddenJsonContract() throws Exception {
        String token = JwtTestSupport.token()
                .issuer("http://issuer.test/realms/test")
                .audience("account")
                .azp("service-a")
                .realmRoles("user")
                .build();
        mockMvc.perform(get("/admin/ping").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("Forbidden"))
                .andExpect(jsonPath("$.path").value("/admin/ping"))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    void publicPathIsAccessibleWithoutTokenButRejectsInvalidAuthorization() throws Exception {
        mockMvc.perform(get("/public"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/public").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/public"));
    }

    @Test
    void realmWithoutOptionalAudienceAndAzpAcceptsTokenWithoutThem() throws Exception {
        String token = JwtTestSupport.token()
                .issuer("http://issuer.test/realms/plain")
                .build();
        mockMvc.perform(get("/secured").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void realmWithAudienceAndAzpRejectsMismatches() throws Exception {
        String wrongAudience = JwtTestSupport.token()
                .issuer("http://issuer.test/realms/test")
                .audience("other-audience")
                .azp("service-a")
                .build();
        mockMvc.perform(get("/secured").header(HttpHeaders.AUTHORIZATION, "Bearer " + wrongAudience))
                .andExpect(status().isUnauthorized());

        String wrongAzp = JwtTestSupport.token()
                .issuer("http://issuer.test/realms/test")
                .audience("account")
                .azp("other-client")
                .build();
        mockMvc.perform(get("/secured").header(HttpHeaders.AUTHORIZATION, "Bearer " + wrongAzp))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        Instant expired = Instant.now().minusSeconds(120);
        String token = JwtTestSupport.token()
                .issuer("http://issuer.test/realms/test")
                .audience("account")
                .azp("service-a")
                .issuedAt(expired.minusSeconds(60))
                .expiresAt(expired)
                .build();
        mockMvc.perform(get("/secured").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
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
        public String publicEndpoint() {
            return "public";
        }

        @GetMapping("/secured")
        public String secured() {
            return "secured";
        }

        @GetMapping("/admin/ping")
        public String admin() {
            return "admin";
        }

        @GetMapping("/client-only/ping")
        public String clientOnly() {
            return "client-only";
        }
    }
}
