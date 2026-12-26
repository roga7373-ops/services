package com.mda.lesson.tokenprovider.autoconfigure;

import org.springframework.boot.autoconfigure.condition.ConditionOutcome;
import org.springframework.boot.autoconfigure.condition.SpringBootCondition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.util.StringUtils;

/**
 * Enables outbound token-provider infrastructure only when the token-service
 * URL is configured. This allows inbound-only services to use the module
 * without configuring outbound client properties.
 */
public class TokenServiceUrlCondition extends SpringBootCondition {

    @Override
    public ConditionOutcome getMatchOutcome(ConditionContext context, AnnotatedTypeMetadata metadata) {
        String url = context.getEnvironment().getProperty("token.provider.url-token-service");
        if (!StringUtils.hasText(url)) {
            url = context.getEnvironment().getProperty("token.provider.urlTokenService");
        }
        if (StringUtils.hasText(url)) {
            return ConditionOutcome.match("token.provider.url-token-service is configured");
        }
        return ConditionOutcome.noMatch("token.provider.url-token-service is not configured");
    }
}
