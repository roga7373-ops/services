package com.mda.lesson.person_service.service;

import com.mda.lesson.time.dto.TimeSeriesResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.mda.lesson.time.api.TimeSeriesApiClient;

@Service
@RequiredArgsConstructor
@Slf4j
public class TimeSeriesService {
    private final TimeSeriesApiClient timeSeriesApiClient;
    private final String FUNCTION = "TIME_SERIES_DAILY";
    private final String SYMBOL = "IBM";

    @Value("${integration.json.api-key}")
    private String apiKey;

    public TimeSeriesResponseDto getTimeSeriesResponseDto() {
        return timeSeriesApiClient.getTimeSeries(
            FUNCTION, SYMBOL, apiKey, null, null
        ).getBody();
    }
}
