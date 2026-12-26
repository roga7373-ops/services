package com.mda.lesson.request_logging.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.Nullable;

import java.util.Collections;
import java.util.Enumeration;

/**
 * Преобразование заголовков servlet-запроса в {@link HttpHeaders} для единого логирования.
 */
public final class ServletHttpHeaders {

    private ServletHttpHeaders() {
    }

    public static HttpHeaders from(@Nullable HttpServletRequest request) {
        HttpHeaders headers = new HttpHeaders();
        if (request == null) {
            return headers;
        }
        Enumeration<String> names = request.getHeaderNames();
        if (names == null) {
            return headers;
        }
        Collections.list(names).forEach(name -> {
            Enumeration<String> values = request.getHeaders(name);
            if (values != null) {
                Collections.list(values).forEach(v -> headers.add(name, v));
            }
        });
        return headers;
    }
}
