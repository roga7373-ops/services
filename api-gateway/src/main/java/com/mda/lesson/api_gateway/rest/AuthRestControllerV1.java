package com.mda.lesson.api_gateway.rest;

import com.mda.lesson.api_gateway.service.TokenService;
import com.mda.lesson.api_gateway.service.UserService;
import com.mda.lesson.individual.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import jakarta.validation.Valid;

@Slf4j
@RestController
@RequiredArgsConstructor
public class AuthRestControllerV1 {

    private final UserService userService;
    private final TokenService tokenService;

    @GetMapping("/v1/auth/me")
    public Mono<ResponseEntity<UserInfoResponse>> getMe(ServerWebExchange exchange) {
        return userService.getUserInfo().map(ResponseEntity::ok);
    }

    @PostMapping("/v1/auth/login")
    public Mono<ResponseEntity<TokenResponse>> login(@Valid @RequestBody Mono<UserLoginRequest> userLoginRequest, ServerWebExchange exchange) {
        return userLoginRequest.flatMap(tokenService::login).map(ResponseEntity::ok);
    }


    @PostMapping("/v1/auth/refresh-token")
    public Mono<ResponseEntity<TokenResponse>> refreshToken(@Valid @RequestBody Mono<TokenRefreshRequest> tokenRefreshRequest, ServerWebExchange exchange) {
        return tokenRefreshRequest.flatMap(tokenService::refreshToken).map(ResponseEntity::ok);
    }

    @PostMapping("/v1/auth/registration")
    public Mono<ResponseEntity<TokenResponse>> registration(@Valid @RequestBody Mono<com.mda.lesson.keycloak.dto.IndividualWriteDto> individualWriteDto, ServerWebExchange exchange) {
        return individualWriteDto.flatMap(userService::register)
                .map(t -> ResponseEntity.status(HttpStatus.CREATED).body(t));
    }

}
