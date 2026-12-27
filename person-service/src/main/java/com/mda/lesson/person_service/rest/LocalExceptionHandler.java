package com.mda.lesson.person_service.rest;

import com.mda.lesson.error_module.dto.ErrorResponseDto;
import com.mda.lesson.error_module.dto.FieldErrorResponseDto;
import com.mda.lesson.error_module.exception.NotFoundException;
import com.mda.lesson.error_module.exception.UnauthorizedException;
import com.mda.lesson.error_module.rest.GlobalExceptionHandler;
import com.mda.lesson.person_service.exception.PersonException;
import com.mda.lesson.person_service.exception.PersonExistException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Import;
import org.springframework.core.MethodParameter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
@Import(GlobalExceptionHandler.class)
@Slf4j
public class LocalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponseDto> handleNotFoundException(final NotFoundException ex) {
        log.info("NotFound: {}", ex.getMessage());
        return error(HttpStatus.NOT_FOUND, "Персона не найдена", List.of());
    }

    @ExceptionHandler(PersonExistException.class)
    public ResponseEntity<ErrorResponseDto> handlePersonExistException(final PersonExistException ex) {
        log.info("Person already exists: {}", ex.getMessage());
        var fieldErrors = List.of(new FieldErrorResponseDto("email", ex.getMessage()));
        return error(HttpStatus.BAD_REQUEST, "Ошибка запроса", fieldErrors);
    }

    @ExceptionHandler(PersonException.class)
    public ResponseEntity<ErrorResponseDto> handlePersonException(final PersonException ex) {
        log.info("Bad request: {}", ex.getMessage());
        var fieldErrors = List.of(new FieldErrorResponseDto(null, ex.getMessage()));
        return error(HttpStatus.BAD_REQUEST, "Ошибка запроса", fieldErrors);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponseDto> handleTypeMismatch(final MethodArgumentTypeMismatchException ex) {
        log.info("Invalid request parameter [{}]: {}", ex.getName(), ex.getMessage());
        var fieldErrors = List.of(new FieldErrorResponseDto(ex.getName(), "Некорректный формат параметра"));
        return error(HttpStatus.BAD_REQUEST, "Ошибка валидации параметров", fieldErrors);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponseDto> handleMethodValidation(final HandlerMethodValidationException ex) {
        log.info("Request validation failed: {}", ex.getMessage());
        List<FieldErrorResponseDto> fieldErrors = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            String fieldName = resolveParameterName(result.getMethodParameter());
            result.getResolvableErrors().forEach(error ->
                    fieldErrors.add(new FieldErrorResponseDto(fieldName, error.getDefaultMessage())));
        }
        return error(HttpStatus.BAD_REQUEST, "Ошибка валидации параметров", fieldErrors);
    }

    private String resolveParameterName(MethodParameter parameter) {
        String parameterName = parameter.getParameterName();
        if (parameterName != null && !parameterName.isBlank()) {
            return parameterName;
        }

        RequestParam requestParam = parameter.getParameterAnnotation(RequestParam.class);
        if (requestParam != null) {
            String name = !requestParam.name().isBlank() ? requestParam.name() : requestParam.value();
            if (!name.isBlank()) {
                return name;
            }
        }

        PathVariable pathVariable = parameter.getParameterAnnotation(PathVariable.class);
        if (pathVariable != null) {
            String name = !pathVariable.name().isBlank() ? pathVariable.name() : pathVariable.value();
            if (!name.isBlank()) {
                return name;
            }
        }

        return "arg" + parameter.getParameterIndex();
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponseDto> handleConstraintViolation(final ConstraintViolationException ex) {
        log.info("Constraint violation: {}", ex.getMessage());
        List<FieldErrorResponseDto> fieldErrors = ex.getConstraintViolations().stream()
                .map(violation -> new FieldErrorResponseDto(
                        resolveViolationField(violation),
                        violation.getMessage()))
                .toList();
        return error(HttpStatus.BAD_REQUEST, "Ошибка валидации параметров", fieldErrors);
    }

    private String resolveViolationField(ConstraintViolation<?> violation) {
        String field = null;
        for (Path.Node node : violation.getPropertyPath()) {
            String name = node.getName();
            if (name != null && !name.isBlank() && !name.startsWith("<")) {
                field = name;
            }
        }
        return field;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDto> handleDataIntegrityViolation(final DataIntegrityViolationException ex) {
        log.warn("Data integrity violation", ex);
        return error(HttpStatus.BAD_REQUEST, "Некорректные данные запроса", List.of());
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ErrorResponseDto> handleRuntimeException(final RuntimeException ex) {
        log.error("Unhandled exception", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервиса", List.of());
    }

    @ExceptionHandler({JwtException.class,
            AuthenticationException.class,
            InvalidBearerTokenException.class,
            UnauthorizedException.class
    })
    public ResponseEntity<ErrorResponseDto> handleJwtException(final Exception ex) {
        log.warn("Unauthorized: {}", ex.getMessage());
        return error(HttpStatus.UNAUTHORIZED, "Ошибка авторизации", List.of());
    }

    @ExceptionHandler(HttpMessageConversionException.class)
    public ResponseEntity<ErrorResponseDto> handleHttpMessageConversion(final HttpMessageConversionException ex) {
        log.info("Invalid request body: {}", ex.getMessage());
        return error(HttpStatus.BAD_REQUEST, "Некорректное тело запроса", List.of());
    }

    private ResponseEntity<ErrorResponseDto> error(
            HttpStatus status,
            String message,
            List<FieldErrorResponseDto> fieldErrors
    ) {
        ErrorResponseDto errorResponse = ErrorResponseDto.builder()
                .timestamp(LocalDateTime.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .fieldErrors(fieldErrors)
                .build();

        return ResponseEntity.status(status).body(errorResponse);
    }
}
