package com.mda.lesson.person_service.mapper;

import com.mda.lesson.person.dto.IndividualUpdateDto;
import com.mda.lesson.person.dto.IndividualWriteDto;
import com.mda.lesson.person_service.entity.Individual;
import com.mda.lesson.person_service.entity.User;
import com.mda.lesson.person_service.util.DateTimeUtil;
import lombok.Setter;
import org.mapstruct.*;
import org.springframework.beans.factory.annotation.Autowired;

import static org.mapstruct.MappingConstants.ComponentModel.SPRING;

@Setter
@Mapper(
        injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        componentModel = SPRING,
        uses = {
                AddressMapper.class,
        }
)
public abstract class UserMapper {

    @Autowired
    protected DateTimeUtil dateTimeUtil;

    @Named("toUser")
    @Mapping(target = "active", constant = "true")
    @Mapping(target = "created", expression = "java(dateTimeUtil.now())")
    @Mapping(target = "updated", expression = "java(dateTimeUtil.now())")
    @Mapping(target = "address", source = ".", qualifiedByName = "toAddress")
    @Mapping(target = "age", source = "age")
    @Mapping(target = "id", ignore = true)
    public abstract User to(IndividualWriteDto dto);

    @BeanMapping(
            ignoreByDefault = true,
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
    )
    @Mapping(target = "updated", expression = "java(dateTimeUtil.now())")
    @Mapping(target = "firstName", source = "firstName")
    @Mapping(target = "lastName", source = "lastName")
    @Mapping(target = "email", source = "email")
    @Mapping(target = "age", source = "age")
    @Mapping(target = "address", expression = "java(addressMapper.update(user, dto))")
    public abstract User update(
            @MappingTarget
            User user,
            IndividualUpdateDto dto
    );

    public User update(Individual individual, IndividualUpdateDto dto) {
        return update(individual.getUser(), dto);
    }
}
