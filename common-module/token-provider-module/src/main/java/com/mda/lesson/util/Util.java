package com.mda.lesson.util;

import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

import java.util.Base64;

public class Util {

    public static String extractIssuer(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length < 1 || parts.length > 4) {
                throw new InvalidBearerTokenException("Invalid token");
            }
            String payload = new String(Base64.getDecoder().decode(parts[1]));
            return new com.fasterxml.jackson.databind.ObjectMapper()
                    .readTree(payload)
                    .get("iss")
                    .asText();
        } catch (JwtException jwtException) {
            throw new JwtException("Invalid token, catch JwtException", jwtException);
        }
        catch (Exception e) {
            throw new JwtException("Invalid token catch Exception", e);
        }
    }
}
