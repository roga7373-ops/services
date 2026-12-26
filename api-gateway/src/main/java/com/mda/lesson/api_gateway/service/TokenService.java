package com.mda.lesson.api_gateway.service;


import com.mda.lesson.api_gateway.mapper.KeycloakMapper;
import com.mda.lesson.api_gateway.mapper.TokenResponseMapper;
import com.mda.lesson.keycloak.api.AuthApi;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.mda.lesson.individual.dto.TokenRefreshRequest;
import com.mda.lesson.individual.dto.TokenResponse;
import com.mda.lesson.individual.dto.UserLoginRequest;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {

    private final KeycloakMapper keycloakMapper;
    private final TokenResponseMapper tokenResponseMapper;
    private final AuthApi authApiClient;

    @WithSpan("tokenService.login")
    public Mono<TokenResponse> login(UserLoginRequest userLoginRequest) {
        var kcUserLoginRequest = keycloakMapper.toKeycloakUserLoginRequest(userLoginRequest);
        return authApiClient.kcLogin(kcUserLoginRequest)
                .doOnNext(t -> log.info("Token successfully generated for email = [{}]", userLoginRequest.getEmail()))
                .doOnError(e -> log.error("Failed to generate token for email = [{}] \n {}", userLoginRequest.getEmail(), e.getMessage()))
                .map(tokenResponseMapper::toTokenResponse);
    }

    @WithSpan("tokenService.refreshToken")
    public Mono<TokenResponse> refreshToken(TokenRefreshRequest tokenRefreshRequest) {
        var kcTokenRefreshRequest = keycloakMapper.toKeycloakTokenRefreshRequest(tokenRefreshRequest);
        return authApiClient.kcRefreshToken(kcTokenRefreshRequest)
                .doOnNext(r -> log.info("Token refreshed successfully"))
                .doOnError(e -> log.error(e.getMessage()))
                .map(tokenResponseMapper::toTokenResponse);
    }
}
