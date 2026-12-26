package com.mda.lesson.interceptor;

import com.mda.lesson.service.TechTokenServiceWebClientImpl;
import com.mda.lesson.util.AuthContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.client.*;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@RequiredArgsConstructor
@Slf4j
public class AuthWebClientFilter implements ExchangeFilterFunction {

    private final TechTokenServiceWebClientImpl techTokenService;

    @Override
    public Mono<ClientResponse> filter(ClientRequest request, ExchangeFunction next) {
        String clientAlias = AuthContext.getClient();

        if (clientAlias == null) {
            return next.exchange(request);
        }

        return techTokenService.getToken(clientAlias)
                .map(token -> ClientRequest.from(request)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .build())
                .flatMap(next::exchange)
                .doOnError(err -> log.error(err.getMessage(), err));
    }
}
