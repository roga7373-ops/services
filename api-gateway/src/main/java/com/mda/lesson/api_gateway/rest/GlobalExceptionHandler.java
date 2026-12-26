package com.mda.lesson.api_gateway.rest;

import com.mda.lesson.error_module.dto.ErrorResponseDto;
import com.mda.lesson.error_module.dto.FieldErrorResponseDto;
import com.mda.lesson.error_module.handler.WebFluxExceptionHandler;
import jakarta.ws.rs.ForbiddenException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
@Import(WebFluxExceptionHandler.class)
public class GlobalExceptionHandler {

    @ExceptionHandler(ForbiddenException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String handle403() {
        return "Access denied";
    }

    /**
     * Ошибка, полученная от внешнего сервиса: возвращаем клиенту исходный HTTP-статус
     * и тело ответа, а не 500.
     */
    @ExceptionHandler(WebClientResponseException.class)
    public Mono<ResponseEntity<Object>> handleWebClientResponseException(
            WebClientResponseException ex,
            ServerWebExchange exchange
    ) {
        HttpStatusCode status = ex.getStatusCode();
        String responseBody = ex.getResponseBodyAsString();

        log.error("Downstream service responded with status={}, body={}", status.value(), responseBody, ex);

        if (!StringUtils.hasText(responseBody)) {
            return Mono.just(ResponseEntity.status(status)
                    .body((Object) buildErrorResponse(status, ex.getMessage(), exchange)));
        }

        return Mono.just(ResponseEntity.status(status)
                .contentType(resolveContentType(ex.getHeaders().getContentType()))
                .body((Object) responseBody));
    }

    /**
     * Внешний сервис недоступен (connection refused, timeout и т.п.) — отвечаем 502.
     */
    @ExceptionHandler(WebClientRequestException.class)
    public Mono<ResponseEntity<Object>> handleWebClientRequestException(
            WebClientRequestException ex,
            ServerWebExchange exchange
    ) {
        log.error("Downstream service is unavailable", ex);

        HttpStatus status = HttpStatus.BAD_GATEWAY;
        return Mono.just(ResponseEntity.status(status)
                .body((Object) buildErrorResponse(status,
                        "Не удалось получить ответ от внешнего сервиса", exchange)));
    }

    private ErrorResponseDto buildErrorResponse(HttpStatusCode status, String message, ServerWebExchange exchange) {
        String reasonPhrase = Optional.ofNullable(HttpStatus.resolve(status.value()))
                .map(HttpStatus::getReasonPhrase)
                .orElse("Downstream service error");

        return ErrorResponseDto.builder()
                .timestamp(LocalDateTime.now())
                .status(status.value())
                .error(reasonPhrase)
                .message(message)
                .path(exchange.getRequest().getPath().value())
                .fieldErrors(List.of(new FieldErrorResponseDto(null, message)))
                .build();
    }

    private MediaType resolveContentType(MediaType contentType) {
        return contentType != null ? contentType : MediaType.APPLICATION_JSON;
    }
}
