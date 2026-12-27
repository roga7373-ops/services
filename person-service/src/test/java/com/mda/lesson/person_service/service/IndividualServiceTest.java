package com.mda.lesson.person_service.service;

import com.mda.lesson.error_module.exception.NotFoundException;
import com.mda.lesson.person.dto.IndividualUpdateDto;
import com.mda.lesson.person.dto.IndividualWriteResponseDto;
import com.mda.lesson.person_service.entity.Address;
import com.mda.lesson.person_service.entity.Individual;
import com.mda.lesson.person_service.entity.User;
import com.mda.lesson.person_service.exception.PersonExistException;
import com.mda.lesson.person_service.mapper.IndividualMapper;
import com.mda.lesson.person_service.repository.AddressRepository;
import com.mda.lesson.person_service.repository.IndividualRepository;
import com.mda.lesson.person_service.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class IndividualServiceTest {

    private static final UUID INDIVIDUAL_ID = UUID.fromString("8a3d6f38-3f7e-4d7e-8f5a-8a09f3b8f111");
    private static final UUID USER_ID = UUID.fromString("4c1c464e-0f50-4c73-9d1d-6e1c9e6d1a11");
    private static final UUID ADDRESS_ID = UUID.fromString("5b2dcf6f-1a61-4d84-ae2e-7f2daf7e2b22");

    private final IndividualRepository individualRepository = mock(IndividualRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final AddressRepository addressRepository = mock(AddressRepository.class);
    private final IndividualMapper individualMapper = mock(IndividualMapper.class);
    private final IndividualService individualService = new IndividualService(
            individualRepository, userRepository, addressRepository, individualMapper);

    private Individual individual;

    @BeforeEach
    void setUp() {
        Address address = new Address();
        address.setId(ADDRESS_ID);

        User user = new User();
        user.setId(USER_ID);
        user.setEmail("old@example.com");
        user.setAddress(address);

        individual = new Individual();
        individual.setId(INDIVIDUAL_ID);
        individual.setUser(user);
    }

    @Test
    void findByIdUsesActiveLookupAndThrowsNotFound() {
        when(individualRepository.findActiveById(INDIVIDUAL_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> individualService.findById(INDIVIDUAL_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void softDeleteUsesActiveLookupAndMarksAllEntities() {
        when(individualRepository.findActiveById(INDIVIDUAL_ID)).thenReturn(Optional.of(individual));

        individualService.softDelete(INDIVIDUAL_ID);

        verify(individualRepository).softDelete(INDIVIDUAL_ID);
        verify(userRepository).softDelete(USER_ID);
        verify(addressRepository).softDelete(ADDRESS_ID);
    }

    @Test
    void hardDeleteUsesAnyLookupSoSoftDeletedRecordCanBeRemoved() {
        when(individualRepository.findAnyById(INDIVIDUAL_ID)).thenReturn(Optional.of(individual));

        individualService.hardDelete(INDIVIDUAL_ID);

        verify(individualRepository).deleteById(INDIVIDUAL_ID);
        verify(individualRepository, never()).findActiveById(INDIVIDUAL_ID);
    }

    @Test
    void updateRejectsEmailOwnedByAnotherPerson() {
        when(individualRepository.findActiveById(INDIVIDUAL_ID)).thenReturn(Optional.of(individual));
        when(individualRepository.existByEmailExcludingId("new@example.com", INDIVIDUAL_ID))
                .thenReturn(Optional.of(new Individual()));

        IndividualUpdateDto dto = updateDto("new@example.com");

        assertThatThrownBy(() -> individualService.update(INDIVIDUAL_ID, dto))
                .isInstanceOf(PersonExistException.class)
                .hasMessage("Персона с таким email уже существует");
        verifyNoInteractions(individualMapper);
        verify(individualRepository, never()).save(any());
    }

    @Test
    void updateAllowsUnchangedEmailWithoutUniquenessLookup() {
        when(individualRepository.findActiveById(INDIVIDUAL_ID)).thenReturn(Optional.of(individual));
        when(individualRepository.save(individual)).thenReturn(individual);

        IndividualWriteResponseDto response = individualService.update(
                INDIVIDUAL_ID, updateDto("old@example.com"));

        assertThat(response.getId()).isEqualTo(INDIVIDUAL_ID.toString());
        verify(individualRepository, never()).existByEmailExcludingId(any(), any());
        ArgumentCaptor<IndividualUpdateDto> captor = ArgumentCaptor.forClass(IndividualUpdateDto.class);
        verify(individualMapper).update(eq(individual), captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("old@example.com");
    }

    @Test
    void updateChecksUniquenessForNewEmail() {
        when(individualRepository.findActiveById(INDIVIDUAL_ID)).thenReturn(Optional.of(individual));
        when(individualRepository.existByEmailExcludingId("new@example.com", INDIVIDUAL_ID))
                .thenReturn(Optional.empty());
        when(individualRepository.save(individual)).thenReturn(individual);

        IndividualWriteResponseDto response = individualService.update(
                INDIVIDUAL_ID, updateDto("new@example.com"));

        assertThat(response.getId()).isEqualTo(INDIVIDUAL_ID.toString());
        verify(individualRepository).existByEmailExcludingId("new@example.com", INDIVIDUAL_ID);
        ArgumentCaptor<IndividualUpdateDto> captor = ArgumentCaptor.forClass(IndividualUpdateDto.class);
        verify(individualMapper).update(eq(individual), captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("new@example.com");
    }

    private static IndividualUpdateDto updateDto(String email) {
        return new IndividualUpdateDto(
                "Ivan",
                "Petrov",
                email,
                "4510 123456",
                "+79990001122");
    }
}
