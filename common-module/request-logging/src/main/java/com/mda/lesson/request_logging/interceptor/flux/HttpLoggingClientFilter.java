package com.mda.lesson.request_logging.interceptor.flux;

import com.mda.lesson.request_logging.config.LoggingProperties;
import com.mda.lesson.request_logging.dto.RequestLogEntry;
import com.mda.lesson.request_logging.service.HttpLoggingService;
import lombok.RequiredArgsConstructor;
import org.reactivestreams.Publisher;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.reactive.ClientHttpRequest;
import org.springframework.http.client.reactive.ClientHttpRequestDecorator;
import org.springframework.web.reactive.function.BodyInserter;
import org.springframework.web.reactive.function.client.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

@RequiredArgsConstructor
public class HttpLoggingClientFilter implements Ordered {

    private final HttpLoggingService loggingService;
    private final LoggingProperties loggingProperties;

    public ExchangeFilterFunction build() {
        return (request, next) -> {

            long start = System.currentTimeMillis();
            StringBuilder requestBody = new StringBuilder();

            String url = safeUrl(request);
            String path = request.url() != null ? request.url().getPath() : "";
            String method = request.method() != null ? request.method().name() : "";

            ClientRequest filteredRequest = ClientRequest.from(request)
                    .body((outputMessage, context) -> {

                        BodyInserter<?, ? super ClientHttpRequest> inserter = request.body();
                        if (inserter == null) {
                            return Mono.empty();
                        }

                        ClientHttpRequestDecorator decorated =
                                new ClientHttpRequestDecorator(outputMessage) {
                                    @Override
                                    public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                                        return super.writeWith(
                                                Flux.from(body).map(dataBuffer -> {
                                                    try {
                                                        byte[] content = new byte[dataBuffer.readableByteCount()];
                                                        dataBuffer.read(content);
                                                        requestBody.append(new String(content, StandardCharsets.UTF_8));
                                                        return dataBuffer.factory().wrap(content);
                                                    } finally {
                                                        DataBufferUtils.release(dataBuffer);
                                                    }
                                                })
                                        );
                                    }
                                };

                        return inserter.insert(decorated, context);
                    })
                    .build();

            return next.exchange(filteredRequest)
                    .flatMap(response -> {

                        HttpStatus status = (HttpStatus) response.statusCode();

                        return response.bodyToMono(String.class)
                                .defaultIfEmpty("")
                                .flatMap(body -> {
                                    String requestPrefix = loggingProperties.getRequestPrefix() != null
                                            ? loggingProperties.getRequestPrefix()
                                            : ">>";
                                    String responsePrefix = loggingProperties.getResponsePrefix() != null
                                            ? loggingProperties.getResponsePrefix()
                                            : "<<";

                                    // ✅ ЛОГ ЗАПРОСА
                                    loggingService.logRequest(new RequestLogEntry(
                                            requestPrefix,
                                            method,
                                            url,
                                            path,
                                            request.headers(),
                                            requestBody.isEmpty() ? null : requestBody.toString(),
                                            HttpLoggingService.REQUEST_SOURCE_WEB_FLUX
                                    ));

                                    // ✅ ЛОГ ОТВЕТА (включая 500!)
                                    loggingService.logResponse(
                                            responsePrefix,
                                            url,
                                            status,
                                            System.currentTimeMillis() - start,
                                            body,
                                            response.headers().asHttpHeaders(),
                                            null
                                    );

                                    // ❗ если ошибка — пробрасываем дальше
                                    if (status.isError()) {
                                        return Mono.error(new WebClientResponseException(
                                                "HTTP error: " + status,
                                                status.value(),
                                                status.getReasonPhrase(),
                                                response.headers().asHttpHeaders(),
                                                body.getBytes(StandardCharsets.UTF_8),
                                                StandardCharsets.UTF_8
                                        ));
                                    }

                                    return Mono.just(
                                            ClientResponse.from(response)
                                                    .body(body)
                                                    .build()
                                    );
                                });
                    })
                    .doOnError(error -> {
                        String requestPrefix = loggingProperties.getRequestPrefix() != null
                                ? loggingProperties.getRequestPrefix()
                                : ">>";
                        String responsePrefix = loggingProperties.getResponsePrefix() != null
                                ? loggingProperties.getResponsePrefix()
                                : "<<";

                        if (error instanceof WebClientRequestException) {
                            {loggingService.logRequest(new RequestLogEntry(
                                    requestPrefix,
                                    method,
                                    url,
                                    path,
                                    request.headers(),
                                    requestBody.isEmpty() ? null : requestBody.toString(),
                                    HttpLoggingService.REQUEST_SOURCE_WEB_FLUX
                            ));}

                            loggingService.logResponse(
                                    responsePrefix,
                                    method,
                                    null,
                                    0,
                                    requestBody.isEmpty() ? null : requestBody.toString(),
                                    request.headers(),
                                    error.getCause()
                            );
                        }

                        // ❗ сюда попадут только НЕ HTTP ошибки (таймауты, коннект и т.д.)
                        if (error instanceof WebClientResponseException) {
                            if (((WebClientResponseException) error).getStatusCode() == null) {

                                loggingService.logRequest(
                                        new RequestLogEntry(
                                        requestPrefix,
                                        method,
                                        url,
                                        path,
                                        request.headers(),
                                        requestBody.isEmpty() ? null : requestBody.toString(),
                                        HttpLoggingService.REQUEST_SOURCE_WEB_FLUX
                                ));


                                loggingService.logResponse(
                                    responsePrefix,
                                    method,
                                    null,
                                    0,
                                    requestBody.isEmpty() ? null : requestBody.toString(),
                                    request.headers(),
                                    error.getCause()
                                );
                            }
                        }




                    });
        };
    }

    private static String safeUrl(ClientRequest request) {
        return request != null && request.url() != null
                ? request.url().toString()
                : "";
    }

    @Override
    public int getOrder() {
        return loggingProperties.getOrder() != null
                ? loggingProperties.getOrder()
                : Ordered.LOWEST_PRECEDENCE;
    }
}