package com.mda.lesson.request_logging.interceptor.mvc;

import com.mda.lesson.request_logging.config.LoggingProperties;
import com.mda.lesson.request_logging.dto.RequestLogEntry;
import com.mda.lesson.request_logging.service.HttpLoggingService;
import feign.Logger;
import feign.Request;
import feign.Response;
import feign.Util;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

@RequiredArgsConstructor
@Slf4j
public class FeignHttpLoggingLogger extends Logger {

    private final HttpLoggingService httpLoggingService;
    private final LoggingProperties loggingProperties;

    @Override
    protected void logRequest(String configKey, Level logLevel, Request request) {
        if (!isLoggingEnabled()) {
            return;
        }

        String body = request.body() != null ? new String(request.body(), StandardCharsets.UTF_8) : "";
        String fullUrl = request.url();
        String method = request.httpMethod().name();

        // Извлекаем путь (без домена и query-параметров) для pathForRules
        String pathForRules = "";
        try {
            pathForRules = URI.create(fullUrl).getPath();
        } catch (Exception ignored) {
            // Фолбэк, если URL некорректный
            log.warn("Could not determine full path for " + fullUrl, ignored);
        }

        HttpHeaders headers = new HttpHeaders();
        request.headers().forEach((key, values) -> headers.put(key, new ArrayList<>(values)));

        String prefix = loggingProperties.getRequestPrefix() != null ? loggingProperties.getRequestPrefix() : ">>";
        httpLoggingService.logRequest(new RequestLogEntry(
                prefix,
                method,
                fullUrl,
                pathForRules,
                headers,
                body,
                HttpLoggingService.REQUEST_SOURCE_FEIGN
        ));
    }

    @Override
    protected Response logAndRebufferResponse(String configKey, Level logLevel, Response response, long elapsedTime) throws IOException {
        if (!isLoggingEnabled()) {
            return response;
        }

        // В Feign стрим тела ответа можно прочитать только один раз.
        // Поэтому мы вычитываем его в массив байтов, логируем, а затем "пересобираем" (rebuffer) ответ.
        byte[] bodyData = null;
        if (response.body() != null && !(response.status() == 204 || response.status() == 205)) {
            bodyData = Util.toByteArray(response.body().asInputStream());
        }

        String body = bodyData != null ? new String(bodyData, StandardCharsets.UTF_8) : "";
        String fullUrl = response.request().url();
        HttpStatus status = HttpStatus.resolve(response.status());

        HttpHeaders headersResponse = new HttpHeaders();
        response.headers().forEach((key, values) -> headersResponse.put(key, new ArrayList<>(values)));

        // Ошибка (Throwable) здесь передается как null, так как мы получили HTTP ответ (даже если это 400 или 500).
        // Feign выбросит FeignException позже (в ErrorDecoder), но залогировать тело ответа сервера нужно именно здесь.
        String prefix = loggingProperties.getResponsePrefix() != null ? loggingProperties.getResponsePrefix() : "<<";
        httpLoggingService.logResponse(
                prefix,
                fullUrl,
                status,
                elapsedTime,
                body,
                headersResponse,
                null);

        // Возвращаем новый объект Response с заново собранным телом
        if (bodyData != null) {
            return response.toBuilder().body(bodyData).build();
        }
        return response;
    }

    @Override
    protected IOException logIOException(String configKey, Level logLevel, IOException ioe, long elapsedTime) {
        if (isLoggingEnabled()) {
            // Логируем жесткие сетевые ошибки (Connection Timeout, Read Timeout и т.д.)
            String prefix = loggingProperties.getResponsePrefix() != null ? loggingProperties.getResponsePrefix() : "<<";
            httpLoggingService.logResponse(
                    prefix,
                    configKey, // Feign не передает URL напрямую в этот метод, configKey содержит имя метода класса
                    null,
                    elapsedTime,
                    null,
                    new HttpHeaders(),
                    ioe);
        }
        return ioe;
    }

    @Override
    protected void log(String configKey, String format, Object... args) {
        // Обязательный для переопределения метод базового класса (используется для внутренних нужд Feign).
        // Оставляем пустым, так как мы логируем всю нужную информацию в методах выше.
    }

    private boolean isLoggingEnabled() {
        return !Boolean.FALSE.equals(loggingProperties.getEnabled());
    }
}
