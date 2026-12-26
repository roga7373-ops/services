package com.mda.lesson.tokenprovider.technical;

import com.mda.lesson.tokenprovider.context.AuthContext;
import feign.Capability;
import feign.Client;
import feign.Request;
import feign.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Retries a Feign call once with a freshly loaded technical token when the
 * downstream service responds with 401.
 */
@RequiredArgsConstructor
@Slf4j
public class FeignTokenRetryCapability implements Capability {

    private static final ThreadLocal<Boolean> INJECTED_AUTHORIZATION = new ThreadLocal<>();

    private final TechnicalTokenProvider tokenProvider;

    static void recordAuthorizationInjected(boolean injected) {
        if (injected) {
            INJECTED_AUTHORIZATION.set(Boolean.TRUE);
        } else {
            INJECTED_AUTHORIZATION.remove();
        }
    }

    @Override
    public Client enrich(Client client) {
        return (request, options) -> {
            boolean moduleInjectedAuthorization = Boolean.TRUE.equals(INJECTED_AUTHORIZATION.get());
            INJECTED_AUTHORIZATION.remove();
            Response response = client.execute(request, options);
            if (response.status() != HttpStatus.UNAUTHORIZED.value()
                    || TokenRequestGuard.isActive()
                    || !moduleInjectedAuthorization) {
                return response;
            }
            String alias = AuthContext.currentClient();
            if (alias == null || alias.isBlank()) {
                return response;
            }
            response.close();
            tokenProvider.invalidate(alias);
            String refreshedToken = tokenProvider.getToken(alias);
            return client.execute(withBearerToken(request, refreshedToken), options);
        };
    }

    private Request withBearerToken(Request request, String token) {
        Map<String, Collection<String>> headers = new LinkedHashMap<>();
        request.headers().forEach((name, values) -> {
            if (!HttpHeaders.AUTHORIZATION.equalsIgnoreCase(name)) {
                headers.put(name, new ArrayList<>(values));
            }
        });
        headers.put(HttpHeaders.AUTHORIZATION, List.of("Bearer " + token));
        return Request.create(
                request.httpMethod(),
                request.url(),
                headers,
                request.body(),
                request.charset(),
                request.requestTemplate()
        );
    }
}
