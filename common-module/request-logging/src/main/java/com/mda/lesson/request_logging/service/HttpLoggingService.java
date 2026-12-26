package com.mda.lesson.request_logging.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mda.lesson.request_logging.config.LoggingProperties;
import com.mda.lesson.request_logging.dto.RequestLogEntry;
import com.mda.lesson.request_logging.util.DescriptionResolverFacade;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import java.util.Set;
import java.util.stream.Collectors;

import static com.mda.lesson.request_logging.util.Helpers.prettyJson;

@Slf4j
@RequiredArgsConstructor
public class HttpLoggingService {

    public static final String REQUEST_SOURCE_MVC = "mvc";
    public static final String REQUEST_SOURCE_WEB_FLUX = "webFlux";
    public static final String REQUEST_SOURCE_FEIGN = "feign";

    private static final String SECTION_REQUEST = "REQUEST";
    private static final String SECTION_RESPONSE = "RESPONSE";
    private static final String LABEL_ACTION = "Выполняется";
    private static final String LABEL_TYPE = "Type";
    private static final String LABEL_URI = "URI";
    private static final String LABEL_STATUS = "Status";
    private static final String LABEL_DURATION = "Duration";
    private static final String LABEL_HEADERS = "Headers";
    private static final String LABEL_BODY = "Body";
    private static final String LABEL_EXCEPTION = "Exception";
    private static final String UNKNOWN_STATUS = "n/a";

    private static final Set<String> DYNAMIC_DESCRIPTION_SOURCES = Set.of(
            REQUEST_SOURCE_MVC,
            REQUEST_SOURCE_WEB_FLUX
    );

    private final ObjectMapper objectMapper;
    private final MaskingService maskingService;
    private final LoggingProperties loggingProperties;
    private final DescriptionResolverFacade descriptionResolverFacade;



    private String resolveDescription(String source, String safeMethod, String safePath) {
        if (DYNAMIC_DESCRIPTION_SOURCES.contains(source)) {
            return descriptionResolverFacade.getDynamicDescription(safeMethod, safePath);
        }
        return descriptionResolverFacade.resolveDescription(safeMethod, safePath);
    }

    public void logRequest(RequestLogEntry requestLog) {

        if (isLoggingEnabled()) {
            return;
        }

        String safePrefix = requestLog.prefix() != null ? requestLog.prefix() : "";
        String safeMethod = requestLog.method() != null ? requestLog.method() : "";
        String safeUrl = requestLog.url() != null ? requestLog.url() : "";
        String safePath = requestLog.pathForRules() != null ? requestLog.pathForRules() : "";
        HttpHeaders headers = requestLog.headers();
        String body = requestLog.body();
        String source = requestLog.source();

        StringBuilder sb = new StringBuilder();
        sb.append(safePrefix).append(" ").append(SECTION_REQUEST).append("\n")
                .append(safePrefix).append(" ").append(LABEL_ACTION).append(": ")
                .append(resolveDescription(source, safeMethod, safePath)).append("\n")
                .append(safePrefix).append(" ").append(LABEL_TYPE).append(": ").append(safeMethod).append("\n")
                .append(safePrefix).append(" ").append(LABEL_URI).append(": ").append(safeUrl).append("\n")
                .append(safePrefix).append(" ").append(LABEL_HEADERS).append(": [\n");

        addHeaders(sb, headers);

        sb.append("]\n");

        addBody(body, safePrefix, sb);
    }

    public void logResponse(String prefix,
                            String uri,
                            HttpStatus status,
                            long duration,
                            String body,
                            HttpHeaders headers,
                            Throwable error) {

        if (isLoggingEnabled()) {
            return;
        }

        String safeUri = uri != null ? uri : "";
        String safePrefix = prefix != null ? prefix : "";

        StringBuilder sb = new StringBuilder();
        sb.append(safePrefix).append(" ").append(SECTION_RESPONSE).append("\n")
                .append(safePrefix).append(" ").append(LABEL_URI).append(": ").append(safeUri).append("\n")
                .append(safePrefix).append(" ").append(LABEL_STATUS).append(": ")
                .append(status != null ? status : UNKNOWN_STATUS)
                .append("\n")
                .append(safePrefix).append(" ").append(LABEL_DURATION).append(": ").append(duration).append("ms\n")
                .append(safePrefix).append(" ").append(LABEL_HEADERS).append(": [\n");

        addHeaders(sb, headers);

        if (error != null) {
            sb.append(safePrefix).append(" ").append(LABEL_EXCEPTION).append(": ")
                    .append(error.getClass().getSimpleName());
            if (error.getMessage() != null && !error.getMessage().isBlank()) {
                sb.append(" — ").append(error.getMessage());
            }
            sb.append("\n");
        }

        addBody(body, safePrefix, sb);
    }

    private void addBody(String body, String safePrefix, StringBuilder sb) {
        if (body != null && !body.isBlank()) {
            if (Boolean.FALSE.equals(loggingProperties.getMask().getIsLogBody())) {
                log.info(sb.toString());
                return;
            }
            sb.append(safePrefix).append(" ").append(LABEL_BODY).append(":\n")
                    .append(prettyJson(mask(maskingService.maskJson(body)), objectMapper))
                    .append("\n");
        }

        log.info(sb.toString());
    }

    private String mask(String str) {
        if (str == null) {
            return null;
        }
        return str.length() > 500 ? str.substring(0, 500) + "...(cut)" : str;
    }

    private void addHeaders(StringBuilder sb, HttpHeaders headers) {
        if (headers != null && !headers.isEmpty()) {
            headers.forEach((name, values) -> {
                if (name == null || values == null) {
                    return;
                }
                String masked = values.stream()
                        .map(v -> maskingService.maskHeaders(name, v))
                        .collect(Collectors.joining(","));
                sb.append("   ").append(name).append("=[").append(masked).append("]\n");
            });
        }
    }

    private boolean isLoggingEnabled() {
        return Boolean.FALSE.equals(loggingProperties.getEnabled());
    }
}
