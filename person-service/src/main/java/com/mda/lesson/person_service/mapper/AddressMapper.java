package com.mda.lesson.person_service.mapper;


import com.mda.lesson.person.dto.AddressDto;
import com.mda.lesson.person.dto.IndividualUpdateDto;
import com.mda.lesson.person.dto.IndividualWriteDto;
import com.mda.lesson.person_service.entity.Address;
import com.mda.lesson.person_service.entity.Country;
import com.mda.lesson.person_service.entity.User;
import com.mda.lesson.person_service.exception.PersonException;
import com.mda.lesson.person_service.repository.CountryRepository;
import com.mda.lesson.person_service.util.DateTimeUtil;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.mapstruct.*;
import org.springframework.beans.factory.annotation.Autowired;

import static org.mapstruct.MappingConstants.ComponentModel.SPRING;

@Setter
@Mapper(
        injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        componentModel = SPRING
)
public abstract class AddressMapper {

    @Autowired
    protected CountryRepository countryRepository;
    @Autowired
    protected DateTimeUtil dateTimeUtil;

    @AfterMapping
    protected void fillUpdateAudit(@MappingTarget Address address) {
        address.setUpdated(dateTimeUtil.now());
    }

    @Named("toAddress")
    @Mapping(target = "active", constant = "true")
    @Mapping(target = "created", expression = "java(dateTimeUtil.now())")
    @Mapping(target = "updated", expression = "java(dateTimeUtil.now())")
    @Mapping(target = "city", source = "address.city")
    @Mapping(target = "zipCode", source = "address.zipCode")
    @Mapping(target = "address", source = "address.address")
    @Mapping(target = "country", source = "address.countryCode", qualifiedByName = "toCountry")
    @Mapping(target = "id", ignore = true)
    public abstract Address to(IndividualWriteDto dto);

    @Named("fromAddress")
    @Mapping(target = "city", source = "city")
    @Mapping(target = "zipCode", source = "zipCode")
    @Mapping(target = "address", source = "address")
    @Mapping(target = "countryCode", source = "country.code")
    public abstract AddressDto from(Address address);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "updated", expression = "java(dateTimeUtil.now())")
    @Mapping(target = "city", source = "address.city")
    @Mapping(target = "zipCode", source = "address.zipCode")
    @Mapping(target = "address", source = "address.address")
    @Mapping(target = "country", source = "address.countryCode", qualifiedByName = "toCountry")
    public abstract Address update(
            @MappingTarget
            Address address,
            IndividualUpdateDto dto
    );

    @Named("toCountry")
    public Country toCountry(String countryCode) {
        return countryRepository.findByCode(countryCode)
                .orElseThrow(() -> new PersonException("Недопустимый код страны: [%s]", countryCode));
    }

    public Address update(User user, IndividualUpdateDto dto) {
        if (dto == null || dto.getAddress() == null) {
            return user.getAddress();
        }
        return update(user.getAddress(), dto);
    }
}
