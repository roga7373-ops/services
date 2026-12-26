package com.mda.lesson.tokenprovider.technical;

import com.mda.lesson.tokenprovider.context.AuthContext;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;

import java.util.Collection;
import java.util.Map;

@RequiredArgsConstructor
public class AuthFeignInterceptor implements RequestInterceptor {

    private final TechnicalTokenProvider tokenProvider;

    @Override
    public void apply(RequestTemplate template) {
        FeignTokenRetryCapability.recordAuthorizationInjected(false);
        if (TokenRequestGuard.isActive() || isTokenClient(template)) {
            return;
        }
        String clientAlias = AuthContext.currentClient();
        if (clientAlias == null || clientAlias.isBlank()) {
            return;
        }
        if (hasAuthorizationHeader(template)) {
            return;
        }
        String token = tokenProvider.getToken(clientAlias);
        template.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        FeignTokenRetryCapability.recordAuthorizationInjected(true);
    }

    private boolean isTokenClient(RequestTemplate template) {
        return template.feignTarget() != null
                && FeignTokenClient.class.equals(template.feignTarget().type());
    }

    private boolean hasAuthorizationHeader(RequestTemplate template) {
        for (Map.Entry<String, Collection<String>> entry : template.headers().entrySet()) {
            if (HttpHeaders.AUTHORIZATION.equalsIgnoreCase(entry.getKey())) {
                return true;
            }
        }
        return false;
    }
}
