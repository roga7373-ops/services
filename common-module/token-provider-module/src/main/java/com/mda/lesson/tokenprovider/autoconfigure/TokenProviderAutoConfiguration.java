package com.mda.lesson.tokenprovider.autoconfigure;

import com.mda.lesson.tokenprovider.config.TokenProperties;
import com.mda.lesson.tokenprovider.config.TokenValidationProperties;
import com.mda.lesson.tokenprovider.context.ClientAliasResolver;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

@AutoConfiguration
@EnableConfigurationProperties({TokenProperties.class, TokenValidationProperties.class})
public class TokenProviderAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ClientAliasResolver clientAliasResolver(TokenProperties properties, Environment environment) {
        return new ClientAliasResolver(properties, environment);
    }
}
