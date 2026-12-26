package com.mda.lesson.api_gateway.mapper;

import com.mda.lesson.individual.dto.TokenResponse;
import com.mda.lesson.keycloak.dto.UserIdResponse;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import static org.mapstruct.InjectionStrategy.CONSTRUCTOR;
import static org.mapstruct.MappingConstants.ComponentModel.SPRING;

@Mapper(componentModel = SPRING, injectionStrategy = CONSTRUCTOR)
public interface TokenResponseMapper {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "accessToken", source = "accessToken")
    @Mapping(target = "refreshToken", source = "refreshToken")
    @Mapping(target = "expiresIn", source = "expiresIn")
    @Mapping(target = "tokenType", source = "tokenType")
    com.mda.lesson.individual.dto.TokenResponse toTokenResponse(
            com.mda.lesson.keycloak.dto.TokenResponse src
    );

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "accessToken", source = "accessToken")
    @Mapping(target = "refreshToken", source = "refreshToken")
    @Mapping(target = "expiresIn", source = "expiresIn")
    @Mapping(target = "tokenType", source = "tokenType")
    com.mda.lesson.keycloak.dto.TokenResponse toTokenResponse(
            com.mda.lesson.individual.dto.TokenResponse src
    );

}