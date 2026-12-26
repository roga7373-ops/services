package com.mda.lesson.request_logging.interceptor.flux;

import com.mda.lesson.request_logging.config.LoggingProperties;
import com.mda.lesson.request_logging.dto.RequestLogEntry;
import com.mda.lesson.request_logging.service.HttpLoggingService;
import com.mda.lesson.request_logging.util.PathFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebExchangeDecorator;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

@RequiredArgsConstructor
public class HttpLoggingWebFilter implements WebFilter, Ordered {

    private final LoggingProperties loggingProperties;
    private final HttpLoggingService httpLoggingService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        URI uri = exchange.getRequest().getURI();
        String path = uri != null ? uri.getPath() : "";
        if (PathFilter.isExcludedPath(path, PathFilter.EXCLUDE_REQ_FILTER)) {
            return chain.filter(exchange);
        }

        long startTime = System.currentTimeMillis();
        BufferingServerWebExchange bufferingExchange = new BufferingServerWebExchange(exchange);

        return logIncomingRequest(bufferingExchange)
                .then(chain.filter(bufferingExchange))
                .doOnSuccess(v -> logOutgoingResponse(bufferingExchange, startTime, null))
                .doOnError(throwable -> logOutgoingResponse(bufferingExchange, startTime, throwable));
    }

    private Mono<Void> logIncomingRequest(BufferingServerWebExchange exchange) {
        if (!isLoggingEnabled()) {
            return exchange.getBufferedRequestBody().then();
        }

        return exchange.getBufferedRequestBody()
                .doOnNext(body -> {
                    String bodyString = new String(body, StandardCharsets.UTF_8);
                    var req = exchange.getRequest();
                    URI uri = req.getURI();
                    var method = req.getMethod();
                    var headers = req.getHeaders();

                    String url = uri != null ? uri.toString() : "";
                    String path = uri != null ? uri.getPath() : "";
                    String methodName = method != null ? method.name() : "";
                    String prefix = loggingProperties.getRequestPrefix() != null ? loggingProperties.getRequestPrefix() : ">>";

                    httpLoggingService.logRequest(new RequestLogEntry(
                            prefix,
                            methodName,
                            url,
                            path,
                            headers,
                            bodyString,
                            HttpLoggingService.REQUEST_SOURCE_WEB_FLUX
                    ));
                })
                .then();
    }

    private void logOutgoingResponse(BufferingServerWebExchange exchange, long startTime, Throwable throwable) {
        if (!isLoggingEnabled()) {
            return;
        }

        long duration = System.currentTimeMillis() - startTime;
        var req = exchange.getRequest();
        URI uri = req.getURI();
        String url = uri != null ? uri.toString() : "";
        var headersResponse = exchange.getResponse().getHeaders();

        HttpStatusCode statusCode = exchange.getResponse().getStatusCode();
        HttpStatus status = statusCode != null
                ? HttpStatus.resolve(statusCode.value())
                : (throwable != null ? HttpStatus.INTERNAL_SERVER_ERROR : null);

        String responseBody = exchange.getBufferedResponseBody()
                .map(body -> new String(body, StandardCharsets.UTF_8))
                .orElse(null);

        String prefix = loggingProperties.getResponsePrefix() != null ? loggingProperties.getResponsePrefix() : "<<";
        httpLoggingService.logResponse(prefix, url, status, duration, responseBody, headersResponse, throwable);
    }

    private boolean isLoggingEnabled() {
        return !Boolean.FALSE.equals(loggingProperties.getEnabled());
    }

    @Override
    public int getOrder() {
        Integer order = loggingProperties.getOrder();
        return order != null ? order : Ordered.LOWEST_PRECEDENCE;
    }

    /**
     * Декоратор для буферизации тела запроса и ответа.
     */
    private static class BufferingServerWebExchange extends ServerWebExchangeDecorator {

        private byte[] requestBodyBytes;
        private byte[] responseBodyBytes;

        BufferingServerWebExchange(ServerWebExchange delegate) {
            super(delegate);
        }

        public Mono<byte[]> getBufferedRequestBody() {
            if (requestBodyBytes != null) {
                return Mono.just(requestBodyBytes);
            }
            return DataBufferUtils.join(getDelegate().getRequest().getBody())
                    .map(dataBuffer -> {
                        byte[] bytes = new byte[dataBuffer.readableByteCount()];
                        dataBuffer.read(bytes);
                        DataBufferUtils.release(dataBuffer);
                        this.requestBodyBytes = bytes;
                        return bytes;
                    });
        }

        public Optional<byte[]> getBufferedResponseBody() {
            return Optional.ofNullable(responseBodyBytes);
        }

        @Override
        public ServerHttpRequest getRequest() {
            return new ServerHttpRequestDecorator(getDelegate().getRequest()) {
                @Override
                public Flux<DataBuffer> getBody() {
                    return getBufferedRequestBody()
                            .flatMapMany(bytes -> Flux.just(
                                    BufferingServerWebExchange.this.getDelegate().getResponse().bufferFactory().wrap(bytes)
                            ));
                }
            };
        }

        @Override
        public ServerHttpResponse getResponse() {
            return new ServerHttpResponseDecorator(getDelegate().getResponse()) {
                @Override
                public Mono<Void> writeWith(org.reactivestreams.Publisher<? extends DataBuffer> body) {
                    return DataBufferUtils.join(Flux.from(body))
                            .doOnNext(dataBuffer -> {
                                byte[] bytes = new byte[dataBuffer.readableByteCount()];
                                dataBuffer.read(bytes);
                                DataBufferUtils.release(dataBuffer);
                                responseBodyBytes = bytes;
                            })
                            .flatMap(dataBuffer -> {
                                DataBuffer copy = BufferingServerWebExchange.this.getDelegate().getResponse()
                                        .bufferFactory().wrap(responseBodyBytes);
                                return super.writeWith(Flux.just(copy));
                            });
                }
            };
        }
    }
}
