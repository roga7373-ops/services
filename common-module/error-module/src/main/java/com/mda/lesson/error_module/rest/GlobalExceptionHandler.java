package com.mda.lesson.error_module.rest;


import com.mda.lesson.error_module.dto.ErrorResponseDto;
import com.mda.lesson.error_module.dto.FieldErrorResponseDto;
import com.mda.lesson.error_module.exception.UnauthorizedException;
import com.mda.lesson.error_module.util.ErrorResponseFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final ErrorResponseFactory factory;

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponseDto> handleValidationExceptions(
            MethodArgumentNotValidException ex) {

        var fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> new FieldErrorResponseDto(
                        error.getField(),
                        error.getDefaultMessage()
                ))
                .collect(Collectors.toList());

        ErrorResponseDto errorResponse = ErrorResponseDto.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Ошибка валидации запроса")
                .fieldErrors(fieldErrors)
                .build();

        return ResponseEntity.badRequest().body(errorResponse);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponseDto> handleConstraintViolationException(
            ConstraintViolationException ex) {

        List<FieldErrorResponseDto> violations = ex.getConstraintViolations()
                .stream()
                .map(violation -> {
                    String fieldName = extractFieldName(violation.getPropertyPath().toString());
                    return new FieldErrorResponseDto(
                            fieldName,
                            violation.getMessage()
                    );
                })
                .collect(Collectors.toList());

        ErrorResponseDto errorResponse = ErrorResponseDto.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Ошибка валидации параметров")
                .fieldErrors(violations)
                .build();

        return ResponseEntity.badRequest().body(errorResponse);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ErrorResponseDto> handleRuntimeException(RuntimeException ex,
                                                                   HttpServletRequest request) {
        var fieldErrors = new FieldErrorResponseDto();
        fieldErrors.setMessage(ex.getMessage());

        var body = factory.build(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Внуренняя ошибка сервиса",
                request.getPathInfo(),
                factory.fromRuntimeException(ex)
        );

        return ResponseEntity.internalServerError().body(body);
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorResponseDto> handleUnauthorizedException(UnauthorizedException ex,
                                                                        HttpServletRequest request) {
        var fieldErrors = new FieldErrorResponseDto();
        fieldErrors.setMessage(ex.getMessage());

        var body = factory.build(
                HttpStatus.UNAUTHORIZED,
                "Не удалось авторизавоться в приложении",
                request.getPathInfo(),
                factory.fromRuntimeException(ex)
        );

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    private String extractFieldName(String propertyPath) {
        // Извлекаем имя поля из пути свойства
        String[] parts = propertyPath.split("\\.");
        return parts.length > 0 ? parts[parts.length - 1] : propertyPath;
    }
}

