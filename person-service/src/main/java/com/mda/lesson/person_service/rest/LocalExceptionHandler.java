package com.mda.lesson.person_service.rest;

import com.mda.lesson.error_module.dto.ErrorResponseDto;
import com.mda.lesson.error_module.dto.FieldErrorResponseDto;
import com.mda.lesson.error_module.exception.UnauthorizedException;
import com.mda.lesson.error_module.rest.GlobalExceptionHandler;
import com.mda.lesson.person_service.exception.PersonExistException;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;

import java.time.LocalDateTime;
import java.util.ArrayList;

@RestControllerAdvice
@Import(GlobalExceptionHandler.class)
@Slf4j
public class LocalExceptionHandler {
    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ResponseEntity<ErrorResponseDto> handleRuntimeException(final RuntimeException ex) {

        log.error("RuntimeException", ex);
        var fieldErrors = new ArrayList<FieldErrorResponseDto>();
        fieldErrors.add(new FieldErrorResponseDto(
                null,
                ex.getMessage()
        ));

        ErrorResponseDto errorResponse = ErrorResponseDto.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase())
                .message("Ошибка обработки")
                .fieldErrors(fieldErrors)
                .build();

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .body(errorResponse);
    }

    @ExceptionHandler(PersonExistException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponseDto> handleRuntimeException(final PersonExistException ex) {
        var fieldErrors = new ArrayList<FieldErrorResponseDto>();
        fieldErrors.add(new FieldErrorResponseDto(
                null,
                ex.getMessage()
        ));

        ErrorResponseDto errorResponse = ErrorResponseDto.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Ошибка запроса")
                .fieldErrors(fieldErrors)
                .build();

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST.value())
                .body(errorResponse);
    }

    @ExceptionHandler({JwtException.class,
            AuthenticationException.class,
            InvalidBearerTokenException.class,
            UnauthorizedException.class
    })
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ResponseEntity<ErrorResponseDto> handleJwtException(Exception ex) {

        log.error("RuntimeException", ex);
        var fieldErrors = new ArrayList<FieldErrorResponseDto>();
        fieldErrors.add(new FieldErrorResponseDto(
                null,
                ex.getMessage()
        ));

        ErrorResponseDto errorResponse = ErrorResponseDto.builder()
                .status(HttpStatus.UNAUTHORIZED.value())
                .timestamp(LocalDateTime.now())
                .error(HttpStatus.UNAUTHORIZED.getReasonPhrase())
                .message("Ошибка обработки")
                .fieldErrors(fieldErrors)
                .build();

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(errorResponse);
    }

    @ExceptionHandler({HttpMessageConversionException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponseDto> handleException(Exception ex) {
        var fieldErrors = new ArrayList<FieldErrorResponseDto>();
        fieldErrors.add(new FieldErrorResponseDto(
                null,
                ex.getMessage()
        ));

        ErrorResponseDto errorResponse = ErrorResponseDto.builder()
                .status(HttpStatus.BAD_REQUEST.value())
                .timestamp(LocalDateTime.now())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Ошибка обработки")
                .fieldErrors(fieldErrors)
                .build();

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse);
    }
}
