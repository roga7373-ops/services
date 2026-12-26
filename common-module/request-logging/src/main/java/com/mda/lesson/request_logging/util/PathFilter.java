package com.mda.lesson.request_logging.util;

import org.springframework.util.AntPathMatcher;

import java.util.List;

public class PathFilter {

    private static final AntPathMatcher pathMatcher = new AntPathMatcher();

    public static boolean isExcludedPath(String path, List<String> excludedPaths) {
        return excludedPaths.stream()
                .anyMatch(excluded -> pathMatcher.match(excluded, path));
    }

    public static final List<String> EXCLUDE_REQ_FILTER = List.of(
            "/v3/api-docs",
            "/v3/api-docs/**",
            "/swagger-ui",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/actuator/**",
            "/actuator/prometheus"
    );

}