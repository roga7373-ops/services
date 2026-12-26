package com.mda.lesson.request_logging.interceptor.mvc;

import com.mda.lesson.request_logging.config.LoggingProperties;
import com.mda.lesson.request_logging.dto.RequestLogEntry;
import com.mda.lesson.request_logging.service.HttpLoggingService;
import com.mda.lesson.request_logging.util.PathFilter;
import com.mda.lesson.request_logging.util.ServletHttpHeaders;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RequiredArgsConstructor
@ConditionalOnMissingBean(HttpLoggingFilter.class)
public class HttpLoggingFilter extends OncePerRequestFilter {

    private final HttpLoggingService httpLoggingService;
    private final LoggingProperties loggingProperties;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        if (path != null && PathFilter.isExcludedPath(path, PathFilter.EXCLUDE_REQ_FILTER)) {
            filterChain.doFilter(request, response);
            return;
        }

        long startTime = System.currentTimeMillis();

        CachedBodyHttpServletRequest wrappedRequest = new CachedBodyHttpServletRequest(request);
        CachedBodyHttpServletResponse wrappedResponse = new CachedBodyHttpServletResponse(response);

        logIncomingRequest(wrappedRequest);

        Throwable error = null;
        try {
            filterChain.doFilter(wrappedRequest, wrappedResponse);
        } catch (Throwable t) {
            error = t;
            throw t;
        } finally {
            logOutgoingResponse(wrappedRequest, wrappedResponse, System.currentTimeMillis() - startTime, error);
            wrappedResponse.copyBodyToResponse();
        }
    }

    private void logIncomingRequest(HttpServletRequest request) throws IOException {
        if (!isLoggingEnabled()) {
            return;
        }

        String body = new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        String fullUrl = request.getRequestURL() != null ? request.getRequestURL().toString() : "";
        String method = request.getMethod() != null ? request.getMethod() : "";
        String pathForRules = pathWithoutContextPath(request);
        String prefix = loggingProperties.getRequestPrefix() != null ? loggingProperties.getRequestPrefix() : ">>";

        httpLoggingService.logRequest(new RequestLogEntry(
                prefix,
                method,
                fullUrl,
                pathForRules,
                ServletHttpHeaders.from(request),
                body,
                HttpLoggingService.REQUEST_SOURCE_MVC
        ));
    }

    private void logOutgoingResponse(HttpServletRequest request,
                                     CachedBodyHttpServletResponse response,
                                     long duration,
                                     Throwable error) throws IOException {

        if (!isLoggingEnabled()) {
            return;
        }

        String body = new String(response.getContentAsByteArray(), StandardCharsets.UTF_8);

        String fullUrl = request.getRequestURL() != null ? request.getRequestURL().toString() : "";
        HttpStatus status = HttpStatus.resolve(response.getStatus());

        HttpHeaders headersResponse = new HttpHeaders();

        for (var head : response.getHeaderNames()) {
            headersResponse.add(head, response.getHeader(head));
        }

        String prefix = loggingProperties.getResponsePrefix() != null ? loggingProperties.getResponsePrefix() : "<<";
        httpLoggingService.logResponse(prefix, fullUrl, status, duration, body, headersResponse, error);
    }

    private static String pathWithoutContextPath(HttpServletRequest request) {
        if (request == null) {
            return "";
        }
        String uri = request.getRequestURI();
        String context = request.getContextPath();
        if (context != null && !context.isEmpty() && uri != null && uri.startsWith(context)) {
            String rest = uri.substring(context.length());
            return rest.isEmpty() ? "/" : rest;
        }
        return uri != null ? uri : "";
    }

    private boolean isLoggingEnabled() {
        return !Boolean.FALSE.equals(loggingProperties.getEnabled());
    }
}
