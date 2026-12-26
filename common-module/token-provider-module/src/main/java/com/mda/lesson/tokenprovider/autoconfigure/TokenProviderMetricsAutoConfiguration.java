package com.mda.lesson.tokenprovider.autoconfigure;

import com.mda.lesson.tokenprovider.technical.MicrometerTokenProviderMetrics;
import com.mda.lesson.tokenprovider.technical.TokenProviderMetrics;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

@AutoConfiguration(afterName = {
        "org.springframework.boot.actuate.autoconfigure.metrics.MetricsAutoConfiguration",
        "org.springframework.boot.actuate.autoconfigure.metrics.CompositeMeterRegistryAutoConfiguration"
})
@ConditionalOnClass(MeterRegistry.class)
public class TokenProviderMetricsAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(TokenProviderMetrics.class)
    public TokenProviderMetrics tokenProviderMetrics(ObjectProvider<MeterRegistry> meterRegistryProvider) {
        MeterRegistry registry = meterRegistryProvider.getIfAvailable();
        return registry == null
                ? TokenProviderMetrics.noop()
                : new MicrometerTokenProviderMetrics(registry);
    }
}
