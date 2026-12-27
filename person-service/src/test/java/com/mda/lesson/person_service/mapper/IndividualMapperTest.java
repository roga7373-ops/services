package com.mda.lesson.person_service.mapper;

import com.mda.lesson.person.dto.AddressWriteDto;
import com.mda.lesson.person.dto.IndividualDto;
import com.mda.lesson.person.dto.IndividualUpdateDto;
import com.mda.lesson.person.dto.IndividualWriteDto;
import com.mda.lesson.person_service.entity.Address;
import com.mda.lesson.person_service.entity.Country;
import com.mda.lesson.person_service.entity.Individual;
import com.mda.lesson.person_service.entity.User;
import com.mda.lesson.person_service.exception.PersonException;
import com.mda.lesson.person_service.repository.CountryRepository;
import com.mda.lesson.person_service.util.DateTimeUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class IndividualMapperTest {

    private CountryRepository countryRepository;
    private IndividualMapper individualMapper;

    @BeforeEach
    void setUp() {
        countryRepository = mock(CountryRepository.class);
        DateTimeUtil dateTimeUtil = new DateTimeUtil(
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

        AddressMapperImpl addressMapper = new AddressMapperImpl();
        addressMapper.setCountryRepository(countryRepository);
        addressMapper.setDateTimeUtil(dateTimeUtil);

        UserMapperImpl userMapper = new UserMapperImpl(addressMapper);
        userMapper.setDateTimeUtil(dateTimeUtil);

        IndividualMapperImpl mapper = new IndividualMapperImpl(userMapper, addressMapper);
        mapper.setDateTimeUtil(dateTimeUtil);
        individualMapper = mapper;
    }

    @Test
    void createMapsAgeAndReturnsAgeInDto() {
        when(countryRepository.findByCode("RUS")).thenReturn(Optional.of(country("RUS")));

        IndividualWriteDto dto = new IndividualWriteDto(
                "Ivan",
                "Petrov",
                "ivan.petrov@example.com",
                "4510 123456",
                "+79990001122",
                new AddressWriteDto("Tverskaya st. 1", "125009", "Moscow", "RUS"));
        dto.setAge(42);

        Individual individual = individualMapper.to(dto);

        assertThat(individual.getUser().getAge()).isEqualTo(42);
        assertThat(individual.getUser().getAddress().getCountry().getCode()).isEqualTo("RUS");

        IndividualDto response = individualMapper.from(individual);

        assertThat(response.getAge()).isEqualTo(42);
        assertThat(response.getAddress().getCountryCode()).isEqualTo("RUS");
    }

    @Test
    void updateWithoutAddressKeepsExistingAddressAndUpdatesAge() {
        Country country = country("RUS");
        Address address = new Address();
        address.setCountry(country);
        address.setAddress("Old address");
        address.setZipCode("111111");
        address.setCity("Old city");

        User user = new User();
        user.setEmail("old@example.com");
        user.setFirstName("Old");
        user.setLastName("Name");
        user.setAddress(address);
        user.setAge(10);

        Individual individual = new Individual();
        individual.setUser(user);
        individual.setPassportNumber("old-passport");
        individual.setPhoneNumber("old-phone");

        IndividualUpdateDto dto = new IndividualUpdateDto(
                "Ivan",
                "Petrov",
                "ivan.petrov@example.com",
                "4510 123456",
                "+79990001122");
        dto.setAge(25);

        individualMapper.update(individual, dto);

        assertThat(user.getAge()).isEqualTo(25);
        assertThat(individual.getPassportNumber()).isEqualTo("4510 123456");
        assertThat(individual.getPhoneNumber()).isEqualTo("+79990001122");
        assertThat(user.getFirstName()).isEqualTo("Ivan");
        assertThat(user.getLastName()).isEqualTo("Petrov");
        assertThat(user.getEmail()).isEqualTo("ivan.petrov@example.com");
        assertThat(user.getAddress()).isSameAs(address);
        assertThat(address.getAddress()).isEqualTo("Old address");
        assertThat(address.getZipCode()).isEqualTo("111111");
        assertThat(address.getCity()).isEqualTo("Old city");
        assertThat(address.getCountry()).isSameAs(country);
        verifyNoInteractions(countryRepository);
    }

    @Test
    void updateWithoutAgePreservesExistingAge() {
        Address address = new Address();
        address.setCountry(country("RUS"));
        address.setAddress("Old address");
        address.setZipCode("111111");
        address.setCity("Old city");

        User user = new User();
        user.setEmail("old@example.com");
        user.setFirstName("Old");
        user.setLastName("Name");
        user.setAddress(address);
        user.setAge(10);

        Individual individual = new Individual();
        individual.setUser(user);
        individual.setPassportNumber("old-passport");
        individual.setPhoneNumber("old-phone");

        IndividualUpdateDto dto = new IndividualUpdateDto(
                "Ivan",
                "Petrov",
                "ivan.petrov@example.com",
                "4510 123456",
                "+79990001122");

        individualMapper.update(individual, dto);

        assertThat(user.getAge()).isEqualTo(10);
        assertThat(user.getAddress()).isSameAs(address);
    }

    @Test
    void updateWithAddressUpdatesExistingAddressAndAge() {
        Country oldCountry = country("RUS");
        Country newCountry = country("BLR");
        when(countryRepository.findByCode("BLR")).thenReturn(Optional.of(newCountry));

        Address address = new Address();
        address.setCountry(oldCountry);
        address.setAddress("Old address");
        address.setZipCode("111111");
        address.setCity("Old city");

        User user = new User();
        user.setEmail("old@example.com");
        user.setFirstName("Old");
        user.setLastName("Name");
        user.setAddress(address);
        user.setAge(10);

        Individual individual = new Individual();
        individual.setUser(user);

        IndividualUpdateDto dto = new IndividualUpdateDto(
                "Ivan",
                "Petrov",
                "ivan.petrov@example.com",
                "4510 123456",
                "+79990001122");
        dto.setAge(26);
        dto.setAddress(new AddressWriteDto("New address", "222222", "Minsk", "BLR"));

        individualMapper.update(individual, dto);

        assertThat(user.getAge()).isEqualTo(26);
        assertThat(user.getAddress()).isSameAs(address);
        assertThat(address.getAddress()).isEqualTo("New address");
        assertThat(address.getZipCode()).isEqualTo("222222");
        assertThat(address.getCity()).isEqualTo("Minsk");
        assertThat(address.getCountry()).isSameAs(newCountry);
        verify(countryRepository).findByCode("BLR");
    }

    @Test
    void createWithUnknownCountryCodeThrowsPersonException() {
        when(countryRepository.findByCode("RU")).thenReturn(Optional.empty());

        IndividualWriteDto dto = new IndividualWriteDto(
                "Ivan",
                "Petrov",
                "ivan.petrov@example.com",
                "4510 123456",
                "+79990001122",
                new AddressWriteDto("Tverskaya st. 1", "125009", "Moscow", "RU"));

        assertThatThrownBy(() -> individualMapper.to(dto))
                .isInstanceOf(PersonException.class)
                .hasMessageContaining("Недопустимый код страны")
                .hasMessageContaining("RU");
    }

    private static Country country(String code) {
        Country country = new Country();
        country.setCode(code);
        country.setName(code);
        return country;
    }
}
