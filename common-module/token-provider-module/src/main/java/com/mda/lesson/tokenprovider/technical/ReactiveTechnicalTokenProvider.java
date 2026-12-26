package com.mda.lesson.tokenprovider.technical;

import reactor.core.publisher.Mono;

public interface ReactiveTechnicalTokenProvider {

    Mono<String> getToken(String clientAlias);

    default Mono<Void> invalidate(String clientAlias) {
        return Mono.empty();
    }
}
