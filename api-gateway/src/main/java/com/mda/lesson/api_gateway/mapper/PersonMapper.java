package com.mda.lesson.api_gateway.mapper;

import com.mda.lesson.individual.dto.IndividualDto;
import com.mda.lesson.individual.dto.IndividualWriteDto;
import com.mda.lesson.individual.dto.IndividualWriteResponseDto;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import static org.mapstruct.MappingConstants.ComponentModel.SPRING;

@Mapper(componentModel = SPRING, injectionStrategy = InjectionStrategy.CONSTRUCTOR)
public interface PersonMapper {

    com.mda.lesson.person.dto.IndividualWriteDto from(IndividualWriteDto dto);

//    com.mda.lesson.keycloak.dto.IndividualWriteDto from(IndividualWriteResponseDto dto);

    com.mda.lesson.person.dto.IndividualDto from(IndividualDto dto);

    IndividualDto from(com.mda.lesson.person.dto.IndividualDto dto);

    IndividualWriteResponseDto from(com.mda.lesson.person.dto.IndividualWriteResponseDto dto);

    IndividualWriteDto from(com.mda.lesson.keycloak.dto.IndividualWriteDto request);
}
