package com.mda.lesson.error_module.handler;

import com.mda.lesson.error_module.exception.ApiException;
import com.mda.lesson.error_module.exception.ForbiddenException;
import com.mda.lesson.error_module.exception.NotFoundException;
import com.mda.lesson.error_module.exception.UnauthorizedException;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import reactor.core.publisher.Mono;

import static org.springframework.http.HttpStatus.*;


public class WebClientErrorFilter {

    private static final String RESOURCE_NOT_FOUND_TEXT = "Resource not found: ";
    private static final String UNAUTHORIZED_TEXT = "Unauthorized: ";
    private static final String FORBIDDEN_TEXT = "Forbidden: ";

    public static ExchangeFilterFunction errorHandlingFilter() {
        return ExchangeFilterFunction.ofResponseProcessor(response -> {

            if (response.statusCode().is2xxSuccessful()) {
                return Mono.just(response);
            }

            return response.bodyToMono(String.class)
                    .defaultIfEmpty("")
                    .flatMap(body -> {

                        HttpStatusCode status = response.statusCode();

                        if (status.is4xxClientError()) {
                            return Mono.error(map4xx(status, body));
                        }

                        if (status.is5xxServerError()) {
                            return Mono.error(map5xx(status, body));
                        }

                        return Mono.error(new ApiException("Unexpected error: " + status));
                    });
        });
    }

    private static RuntimeException map4xx(HttpStatusCode status, String body) {
        return switch (status) {
            case NOT_FOUND -> new NotFoundException(RESOURCE_NOT_FOUND_TEXT + body);
            case UNAUTHORIZED -> new UnauthorizedException(UNAUTHORIZED_TEXT + body);
            case FORBIDDEN -> new ForbiddenException(FORBIDDEN_TEXT + body);
            //case BAD_REQUEST -> new BadRequestException("Bad request: " + body);
            default -> new ApiException("Client error: " + status + " body=" + body);
        };
    }

    private static RuntimeException map5xx(HttpStatusCode status, String body) {
        return new ApiException("External service error: " + status + " body=" + body);
    }
}
