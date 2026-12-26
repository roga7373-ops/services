package com.mda.lesson.request_logging.dto;

import org.springframework.http.HttpHeaders;

public record RequestLogEntry(
        String prefix,
        String method,
        String url,
        String pathForRules,
        HttpHeaders headers,
        String body,
        String source
) { }
