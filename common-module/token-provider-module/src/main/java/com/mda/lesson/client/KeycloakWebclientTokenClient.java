package com.mda.lesson.client;

import com.mda.lesson.config.TokenProperties;
import com.mda.lesson.dto.TechTokenRequest;
import com.mda.lesson.dto.TokenResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;


@RequiredArgsConstructor
@Slf4j
public class KeycloakWebclientTokenClient {
    private final WebClient.Builder webClient;
    private final TokenProperties tokenProviderProperties;

    public Mono<TokenResponse> getToken(String clientId) {

        var secret = tokenProviderProperties.getClients().get(clientId).getClientSecret();

        var reqBody = new TechTokenRequest(clientId, secret);

        return webClient.build()
                .post()
                .uri(tokenProviderProperties.getUrlTokenService() + "/v1/keycloak/tech/token")
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue(reqBody))
                .retrieve()
                .bodyToMono(TokenResponse.class)
                .doOnError(err -> log.error(err.getMessage(), err));
    }
}
