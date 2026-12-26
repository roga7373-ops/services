package com.mda.lesson.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mda.lesson.dto.ErrorResponseDto;
import com.mda.lesson.dto.FieldErrorResponseDto;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class CustomServletAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper mapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException) throws IOException, ServletException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        String detail = "Invalid token";
        if (authException instanceof InvalidBearerTokenException) {
            Throwable cause = authException.getCause();
            if (cause instanceof JwtValidationException jve) {
                detail = jve.getErrors().stream()
                        .map(OAuth2Error::getDescription)
                        .collect(Collectors.joining(", "));
            } else if (cause != null) {
                detail = cause.getMessage();
            }
        } else {
            detail = authException.getMessage();
        }

        ErrorResponseDto body = ErrorResponseDto.builder()
                .timestamp(LocalDateTime.now())
                .error(HttpStatus.UNAUTHORIZED.getReasonPhrase())
                .message(detail)
                .fieldErrors(List.of(new FieldErrorResponseDto(null, detail)))
                .build();

        mapper.writeValue(response.getOutputStream(), body);
    }
}
