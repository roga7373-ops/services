package com.mda.lesson.tokenprovider.support;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.extension.ResponseDefinitionTransformerV2;
import com.github.tomakehurst.wiremock.http.Request;
import com.github.tomakehurst.wiremock.http.ResponseDefinition;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import org.springframework.http.HttpHeaders;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;

/**
 * WireMock-backed HTTP stub for the token service and target endpoints used by
 * outbound integration tests.
 */
public final class TokenServiceStub {

    private final WireMockServer server;
    private final RecordingTransformer transformer;

    public TokenServiceStub() {
        this.transformer = new RecordingTransformer();
        this.server = new WireMockServer(WireMockConfiguration.wireMockConfig()
                .dynamicPort()
                .extensions(transformer));
        this.server.start();
        this.server.stubFor(any(anyUrl()).willReturn(aResponse()
                .withTransformers(transformer.getName())));
    }

    public String baseUrl() {
        String url = server.baseUrl();
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public void reset() {
        transformer.reset();
        server.resetRequests();
    }

    public void stop() {
        server.stop();
    }

    public int tokenCount(String clientId) {
        return transformer.tokenCount(clientId);
    }

    public String lastHelloAuthorization() {
        return transformer.lastHelloAuthorization();
    }

    public String lastWithAuthAuthorization() {
        return transformer.lastWithAuthAuthorization();
    }

    public List<String> withAuthUnauthorizedAuthorizations() {
        return transformer.withAuthUnauthorizedAuthorizations();
    }

    public List<String> unauthorizedOnceAuthorizations() {
        return transformer.unauthorizedOnceAuthorizations();
    }

    private static final class RecordingTransformer implements ResponseDefinitionTransformerV2 {

        private static final Pattern CLIENT_ID_PATTERN = Pattern.compile("\"clientId\"\\s*:\\s*\"([^\"]+)\"");
        private final Map<String, AtomicInteger> tokenCounts = new ConcurrentHashMap<>();
        private final AtomicInteger unauthorizedOnceRequests = new AtomicInteger();
        private final List<String> helloAuthorizations = Collections.synchronizedList(new ArrayList<>());
        private final List<String> withAuthAuthorizations = Collections.synchronizedList(new ArrayList<>());
        private final List<String> withAuthUnauthorizedAuthorizations = Collections.synchronizedList(new ArrayList<>());
        private final List<String> unauthorizedOnceAuthorizations = Collections.synchronizedList(new ArrayList<>());

        @Override
        public String getName() {
            return "recording-token-service";
        }

        void reset() {
            tokenCounts.clear();
            unauthorizedOnceRequests.set(0);
            helloAuthorizations.clear();
            withAuthAuthorizations.clear();
            withAuthUnauthorizedAuthorizations.clear();
            unauthorizedOnceAuthorizations.clear();
        }

        int tokenCount(String clientId) {
            AtomicInteger counter = tokenCounts.get(clientId);
            return counter == null ? 0 : counter.get();
        }

        String lastHelloAuthorization() {
            return last(helloAuthorizations);
        }

        String lastWithAuthAuthorization() {
            return last(withAuthAuthorizations);
        }

        List<String> withAuthUnauthorizedAuthorizations() {
            synchronized (withAuthUnauthorizedAuthorizations) {
                return List.copyOf(withAuthUnauthorizedAuthorizations);
            }
        }

        List<String> unauthorizedOnceAuthorizations() {
            synchronized (unauthorizedOnceAuthorizations) {
                return List.copyOf(unauthorizedOnceAuthorizations);
            }
        }

        private String last(List<String> values) {
            synchronized (values) {
                return values.isEmpty() ? null : values.get(values.size() - 1);
            }
        }

        @Override
        public ResponseDefinition transform(ServeEvent serveEvent) {
            return transform(serveEvent.getRequest());
        }

        private ResponseDefinition transform(Request request) {
            String path = request.getUrl();
            if (path == null) {
                return new ResponseDefinitionBuilder().withStatus(404).build();
            }
            if (path.equals("/v1/keycloak/tech/token")) {
                return tokenResponse(request);
            }
            if (path.equals("/hello")) {
                helloAuthorizations.add(request.getHeader(HttpHeaders.AUTHORIZATION));
                return textResponse("hello");
            }
            if (path.equals("/with-auth")) {
                withAuthAuthorizations.add(request.getHeader(HttpHeaders.AUTHORIZATION));
                return textResponse("ok");
            }
            if (path.equals("/with-auth-unauthorized")) {
                withAuthUnauthorizedAuthorizations.add(request.getHeader(HttpHeaders.AUTHORIZATION));
                return new ResponseDefinitionBuilder()
                        .withStatus(401)
                        .withBody("unauthorized")
                        .build();
            }
            if (path.equals("/unauthorized-once")) {
                unauthorizedOnceAuthorizations.add(request.getHeader(HttpHeaders.AUTHORIZATION));
                if (unauthorizedOnceRequests.incrementAndGet() == 1) {
                    return new ResponseDefinitionBuilder()
                            .withStatus(401)
                            .withBody("unauthorized")
                            .build();
                }
                return textResponse("recovered");
            }
            return new ResponseDefinitionBuilder().withStatus(404).build();
        }

        private ResponseDefinition tokenResponse(Request request) {
            Matcher matcher = CLIENT_ID_PATTERN.matcher(request.getBodyAsString());
            String clientId = matcher.find() ? matcher.group(1) : "unknown";
            int count = tokenCounts.computeIfAbsent(clientId, key -> new AtomicInteger()).incrementAndGet();
            if ("retry-ok-client".equals(clientId)) {
                if (count == 1) {
                    return new ResponseDefinitionBuilder()
                            .withStatus(503)
                            .withBody("unavailable")
                            .build();
                }
                return jsonToken("token-" + clientId + "-" + count, 300);
            }
            if ("retry-fail-client".equals(clientId)) {
                return new ResponseDefinitionBuilder()
                        .withStatus(503)
                        .withBody("unavailable")
                        .build();
            }
            if ("fatal-4xx-client".equals(clientId)) {
                return new ResponseDefinitionBuilder()
                        .withStatus(400)
                        .withBody("{\"error\":\"invalid_client\"}")
                        .build();
            }
            if ("bad-response-client".equals(clientId)) {
                return new ResponseDefinitionBuilder()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"access_token\":\" \",\"expires_in\":300,\"token_type\":\"Bearer\"}")
                        .build();
            }
            if ("empty-response-client".equals(clientId)) {
                return new ResponseDefinitionBuilder()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("")
                        .build();
            }
            if ("timeout-client".equals(clientId)) {
                return new ResponseDefinitionBuilder()
                        .withStatus(200)
                        .withFixedDelay(1000)
                        .withBody("delayed")
                        .build();
            }
            if ("single-flight-client".equals(clientId)) {
                try {
                    Thread.sleep(300);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
            long expiresIn = "short-ttl-client".equals(clientId) ? 60 : 300;
            return jsonToken("token-" + clientId + "-" + count, expiresIn);
        }

        private ResponseDefinition jsonToken(String token, long expiresIn) {
            return new ResponseDefinitionBuilder()
                    .withStatus(200)
                    .withHeader("Content-Type", "application/json")
                    .withBody("{\"access_token\":\"" + token + "\",\"expires_in\":" + expiresIn
                            + ",\"token_type\":\"Bearer\"}")
                    .build();
        }

        private ResponseDefinition textResponse(String body) {
            return new ResponseDefinitionBuilder()
                    .withStatus(200)
                    .withHeader("Content-Type", "text/plain")
                    .withBody(body)
                    .build();
        }
    }
}
