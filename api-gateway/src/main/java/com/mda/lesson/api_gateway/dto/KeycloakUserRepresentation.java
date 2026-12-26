package com.mda.lesson.api_gateway.dto;

import java.util.Map;

public record KeycloakUserRepresentation(
        String id,
        String username,
        String email,
        Boolean enabled,
        Boolean emailVerified,
        Map<String, String> attributes
) {
}
