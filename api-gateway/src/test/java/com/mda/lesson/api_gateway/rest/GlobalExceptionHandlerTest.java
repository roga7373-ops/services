package com.mda.lesson.api_gateway.rest;

import com.mda.lesson.error_module.handler.WebFluxExceptionHandler;
import com.mda.lesson.error_module.util.ErrorResponseFactory;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void forwardsDownstreamStatusAndBody() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        byte[] body = "{\"error\":\"User already exists\"}".getBytes(StandardCharsets.UTF_8);

        WebClientResponseException ex = WebClientResponseException.create(
                HttpStatus.CONFLICT.value(),
                HttpStatus.CONFLICT.getReasonPhrase(),
                headers,
                body,
                StandardCharsets.UTF_8
        );

        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/v1/auth/registration")
        );

        ResponseEntity<Object> response = handler.handleWebClientResponseException(ex, exchange).block();

        assertNotNull(response);
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_JSON, response.getHeaders().getContentType());
        assertEquals("{\"error\":\"User already exists\"}", response.getBody());
    }

    @Test
    void writesForwardedBodyAsIs() {
        WebTestClient client = WebTestClient.bindToController(new TestController())
                .controllerAdvice(new GlobalExceptionHandler())
                .build();

        client.get().uri("/test")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody(String.class)
                .isEqualTo("{\"error\":\"User already exists\"}");
    }

    @Test
    void registersErrorModuleAdviceForFallbackHandling() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(ErrorResponseFactory.class);
            context.register(GlobalExceptionHandler.class);
            context.refresh();

            assertNotNull(context.getBean(WebFluxExceptionHandler.class));
        }
    }

    @RestController
    static class TestController {

        @GetMapping("/test")
        Mono<Void> test() {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            byte[] body = "{\"error\":\"User already exists\"}".getBytes(StandardCharsets.UTF_8);

            return Mono.error(WebClientResponseException.create(
                    HttpStatus.CONFLICT.value(),
                    HttpStatus.CONFLICT.getReasonPhrase(),
                    headers,
                    body,
                    StandardCharsets.UTF_8
            ));
        }
    }
}
