package com.mda.lesson.error_module.handler;

import com.mda.lesson.error_module.dto.ErrorResponseDto;
import com.mda.lesson.error_module.dto.FieldErrorResponseDto;
import com.mda.lesson.error_module.exception.ApiException;
import com.mda.lesson.error_module.exception.UnauthorizedException;
import com.mda.lesson.error_module.util.ErrorResponseFactory;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@RestControllerAdvice
@RequiredArgsConstructor
public class WebFluxExceptionHandler {

    private final ErrorResponseFactory factory;

    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ErrorResponseDto>> handleValidation(
            WebExchangeBindException ex,
            ServerWebExchange exchange
    ) {

        var fieldErrors = factory.fromBindingErrors(
                ex.getBindingResult().getFieldErrors()
        );

        var body = factory.build(
                HttpStatus.BAD_REQUEST,
                "Ошибка валидации запроса",
                exchange.getRequest().getPath().value(),
                fieldErrors
        );

        return Mono.just(ResponseEntity.badRequest().body(body));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public Mono<ResponseEntity<ErrorResponseDto>> handleConstraint(
            ConstraintViolationException ex,
            ServerWebExchange exchange
    ) {

        var body = factory.build(
                HttpStatus.BAD_REQUEST,
                "Ошибка валидации параметров",
                exchange.getRequest().getPath().value(),
                factory.fromConstraintViolations(ex.getConstraintViolations())
        );

        return Mono.just(ResponseEntity.badRequest().body(body));
    }

    @ExceptionHandler(RuntimeException.class)
    public Mono<ResponseEntity<ErrorResponseDto>> handleRuntimeException(RuntimeException ex,
                                                                         ServerWebExchange exchange) {
        var fieldErrors = new FieldErrorResponseDto();
        fieldErrors.setMessage(ex.getMessage());

        var body = factory.build(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Внуренняя ошибка сервиса",
                exchange.getRequest().getPath().value(),
                factory.fromRuntimeException(ex)
        );

        return Mono.just(ResponseEntity.internalServerError().body(body));
    }

    @ExceptionHandler(UnauthorizedException.class)
    public Mono<ResponseEntity<ErrorResponseDto>> handleUnauthorizedException(UnauthorizedException ex,
                                                                         ServerWebExchange exchange) {
        var fieldErrors = new FieldErrorResponseDto();
        fieldErrors.setMessage(ex.getMessage());

        var body = factory.build(
                HttpStatus.UNAUTHORIZED,
                "Не удалось авторизавоться в приложении",
                exchange.getRequest().getPath().value(),
                factory.fromRuntimeException(ex)
        );

        return Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body));
    }

    @ExceptionHandler(ApiException.class)
    public Mono<ResponseEntity<ErrorResponseDto>> handleApiException(ApiException ex,
                                                                              ServerWebExchange exchange) {
        var fieldErrors = new FieldErrorResponseDto();
        fieldErrors.setMessage(ex.getMessage());

        var body = factory.build(
                HttpStatus.BAD_GATEWAY,
                "Не удалось получить ответ от сервиса поставщика",
                exchange.getRequest().getPath().value(),
                factory.fromRuntimeException(ex)
        );

        return Mono.just(ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(body));
    }
}
