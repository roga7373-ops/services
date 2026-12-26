package com.mda.lesson.person_service.rest;

import com.mda.lesson.person_service.service.TimeSeriesService;
import com.mda.lesson.time.api.InternalTimeSeriesApi;
import com.mda.lesson.time.dto.TimeSeriesResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Slf4j
public class TimeSeriesControllerV1 implements InternalTimeSeriesApi {
    private final TimeSeriesService timeSeriesService;


    @Override
    public ResponseEntity<TimeSeriesResponseDto> internalGetTimeSeries() {
        return ResponseEntity.ok(timeSeriesService.getTimeSeriesResponseDto());
    }
}
