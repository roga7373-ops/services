package com.mda.lesson.request_logging.util;

import com.mda.lesson.request_logging.config.LoggingProperties;
import com.mda.lesson.request_logging.config.LoggingProperties.DynamicDescription;
import lombok.RequiredArgsConstructor;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;

@RequiredArgsConstructor
public class DescriptionResolverFacade {

    private final LoggingProperties loggingProperties;
    private final PathMatcher pathMatcher = new AntPathMatcher();

    public String getDynamicDescription(String method, String path) {
        return resolveDescription(method, path);
    }

    public String resolveDescription(String method, String path) {
        if (loggingProperties.getDynamicDescription().getRules() == null
                || loggingProperties.getDynamicDescription().getRules().isEmpty()) {
            return DEFAULT_DESCRIPTION;
        }
        String m = method != null ? method : "";
        String p = path != null ? path : "";
        return loggingProperties.getDynamicDescription().getRules()
                .stream()
                .filter(rule -> rule != null && rule.getMethod() != null && rule.getPathPattern() != null)
                .filter(rule -> rule.getMethod().equalsIgnoreCase(m))
                .filter(rule -> pathMatcher.match(rule.getPathPattern(), p))
                .findFirst()
                .map(DynamicDescription.ActionRule::getDescription)
                .filter(desc -> desc != null && !desc.isBlank())
                .orElse(DEFAULT_DESCRIPTION);
    }

    private static final String DEFAULT_DESCRIPTION = "запрос на получение данных";
}
