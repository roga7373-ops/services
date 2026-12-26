package com.mda.lesson.api_gateway.service;


import com.mda.lesson.api_gateway.mapper.PersonMapper;
import com.mda.lesson.api_gateway.mapper.TokenResponseMapper;
import com.mda.lesson.error_module.exception.UnauthorizedException;
import com.mda.lesson.individual.dto.TokenResponse;
import com.mda.lesson.individual.dto.UserInfoResponse;
import com.mda.lesson.keycloak.api.AuthApi;
import com.mda.lesson.keycloak.api.UsersApi;
import com.mda.lesson.keycloak.dto.IndividualWriteDto;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.ZoneOffset;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final PersonService personService;

    private final TokenResponseMapper tokenResponseMapper;
    private final PersonMapper personMapper;
    private final UsersApi usersApiClient;
    private final AuthApi authApiClient;

    @WithSpan(value = "userService.getCurrentUserInfo")
    public Mono<UserInfoResponse> getUserInfo() {
        return ReactiveSecurityContextHolder.getContext().map(SecurityContext::getAuthentication).flatMap(UserService::getUserInfoResponseMono).switchIfEmpty(Mono.error(new UnauthorizedException("No authentication present")));
    }

    private static Mono<UserInfoResponse> getUserInfoResponseMono(Authentication authentication) {
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            var userInfoResponse = new UserInfoResponse();
            userInfoResponse.setId(jwt.getSubject());
            userInfoResponse.setEmail(jwt.getClaimAsString("email"));
            userInfoResponse.setRoles(jwt.getClaimAsStringList("roles"));

            if (jwt.getIssuedAt() != null) {
                userInfoResponse.setCreatedAt(jwt.getIssuedAt().atOffset(ZoneOffset.UTC));
            }
            log.info("User[email={}] was successfully get info", jwt.getClaimAsString("email"));

            return Mono.just(userInfoResponse);
        }

        log.error("Can not get current user info: Invalid principal");
        return Mono.error(new UnauthorizedException("Can not get current user info: Invalid principal"));
    }

    @WithSpan("userService.register")
    public Mono<TokenResponse> register(IndividualWriteDto request) {
        return personService.register(personMapper.from(request))
                .flatMap(personId ->
                        usersApiClient.kcCreateUserWithPermanentPassword(request)
                                .onErrorResume(err -> {
                                            log.error("Failed to create Keycloak user, compensating person registration", err);
                                            return personService
                                                    .compensateRegistration(personId.getId().toString())
                                                    .onErrorResume(compensationError -> {
                                                        log.error("Failed to compensate person registration", compensationError);
                                                        return Mono.empty();
                                                    })
                                                    .then(Mono.error(err));
                                        }
                                )

                )
                .map(tokenResponseMapper::toTokenResponse);

    }

}
