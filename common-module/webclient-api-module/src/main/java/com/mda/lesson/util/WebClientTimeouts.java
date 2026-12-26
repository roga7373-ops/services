package com.mda.lesson.util;

import io.netty.channel.ChannelOption;
import lombok.experimental.UtilityClass;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@UtilityClass
public final class WebClientTimeouts {

    public static void apply(WebClient.Builder builder, ResolvedEndpointSettings settings) {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, millisBounded(settings.connectTimeout()))
                .responseTimeout(settings.responseTimeout());
        builder.clientConnector(new ReactorClientHttpConnector(httpClient));
        builder.exchangeStrategies(ExchangeStrategies.builder()
                .codecs(configurer -> configurer
                        .defaultCodecs()
                        .maxInMemorySize(maxInMemorySizeBytes(settings.maxInMemorySize())))
                .build());
    }

    static int millisBounded(Duration duration) {
        long ms = duration.toMillis();
        if (ms <= 0) {
            return 5_000;
        }
        return ms > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) ms;
    }

    static int maxInMemorySizeBytes(org.springframework.util.unit.DataSize size) {
        long bytes = size.toBytes();
        if (bytes <= 0) {
            return 256 * 1024;
        }
        return bytes > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) bytes;
    }
}
