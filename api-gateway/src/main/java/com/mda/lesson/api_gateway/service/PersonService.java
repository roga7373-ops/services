package com.mda.lesson.api_gateway.service;

import com.mda.lesson.api_gateway.mapper.PersonMapper;
import com.mda.lesson.individual.dto.IndividualWriteDto;
import com.mda.lesson.individual.dto.IndividualWriteResponseDto;
import com.mda.lesson.person.api.PersonApi;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
@Service
public class PersonService {

    private final PersonApi personApiClient;
    private final PersonMapper personMapper;

    @WithSpan("personService.register")
    public Mono<IndividualWriteResponseDto> register(IndividualWriteDto request) {
        return personApiClient.registration(personMapper.from(request))
                .map(personMapper::from)
                .subscribeOn(Schedulers.boundedElastic())
                .doOnNext(person -> log.info("Person registered id: {}", person.getId()));
    }

    @WithSpan("personService.compensateRegistration")
    public Mono<Void> compensateRegistration(String id) {

        return personApiClient.compensateRegistration(UUID.fromString(id))
                .subscribeOn(Schedulers.boundedElastic())
                .then();

    }
}
