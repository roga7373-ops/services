package com.mda.lesson.tokenprovider.technical;

import com.mda.lesson.tokenprovider.context.AuthContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import reactor.core.publisher.Mono;

@RequiredArgsConstructor
@Slf4j
public class AuthWebClientFilter implements ExchangeFilterFunction {

    private final ReactiveTechnicalTokenProvider tokenProvider;

    @Override
    public Mono<ClientResponse> filter(ClientRequest request, ExchangeFunction next) {
        return Mono.deferContextual(contextView -> {
            String alias = resolveAlias(contextView);
            if (alias == null || alias.isBlank()) {
                return next.exchange(request);
            }
            if (request.headers().containsKey(HttpHeaders.AUTHORIZATION)) {
                return next.exchange(request);
            }
            return sendWithNewToken(request, next, alias)
                    .flatMap(response -> {
                        if (response.statusCode() == HttpStatus.UNAUTHORIZED) {
                            return response.releaseBody()
                                    .then(tokenProvider.invalidate(alias))
                                    .then(sendWithNewToken(request, next, alias));
                        }
                        return Mono.just(response);
                    });
        });
    }

    private Mono<ClientResponse> sendWithNewToken(
            ClientRequest request,
            ExchangeFunction next,
            String alias
    ) {
        return tokenProvider.getToken(alias)
                .flatMap(token -> next.exchange(withBearer(request, token)));
    }

    private String resolveAlias(reactor.util.context.ContextView contextView) {
        Object value = contextView.getOrDefault(AuthContext.REACTIVE_CLIENT_KEY, null);
        return value instanceof String s ? s : null;
    }

    private ClientRequest withBearer(ClientRequest request, String token) {
        return ClientRequest.from(request)
                .headers(headers -> headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .build();
    }
}
