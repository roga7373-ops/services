package com.mda.lesson.tokenprovider.technical;

import com.mda.lesson.tokenprovider.config.TokenProperties;
import com.mda.lesson.tokenprovider.dto.TechTokenRequest;
import com.mda.lesson.tokenprovider.dto.TokenResponse;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.net.URI;
import java.time.Duration;

public class WebClientTokenClient {

    private final WebClient webClient;
    private final URI tokenUri;

    public WebClientTokenClient(TokenProperties properties) {
        this.tokenUri = TokenServiceUri.buildTokenUri(properties.getUrlTokenService());
        long connectTimeoutMs = Math.max(1L, properties.getConnectTimeoutMs());
        long readTimeoutMs = Math.max(1L, properties.getReadTimeoutMs());
        HttpClient httpClient = HttpClient.create()
                .option(io.netty.channel.ChannelOption.CONNECT_TIMEOUT_MILLIS,
                        (int) Math.min(Integer.MAX_VALUE, connectTimeoutMs))
                .responseTimeout(Duration.ofMillis(readTimeoutMs));
        this.webClient = WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();
    }

    public Mono<TokenResponse> getToken(String clientId, String clientSecret) {
        return webClient.post()
                .uri(tokenUri)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new TechTokenRequest(clientId, clientSecret))
                .retrieve()
                .bodyToMono(TokenResponse.class)
                .switchIfEmpty(Mono.error(new TokenProviderException("Token service returned an empty response")));
    }
}
