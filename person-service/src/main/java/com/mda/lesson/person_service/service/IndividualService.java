package com.mda.lesson.person_service.service;


import com.mda.lesson.error_module.exception.NotFoundException;
import com.mda.lesson.person.dto.IndividualDto;
import com.mda.lesson.person.dto.IndividualPageDto;
import com.mda.lesson.person.dto.IndividualUpdateDto;
import com.mda.lesson.person.dto.IndividualWriteDto;
import com.mda.lesson.person.dto.IndividualWriteResponseDto;
import com.mda.lesson.person_service.exception.PersonExistException;
import com.mda.lesson.person_service.mapper.IndividualMapper;
import com.mda.lesson.person_service.repository.AddressRepository;
import com.mda.lesson.person_service.repository.IndividualRepository;
import com.mda.lesson.person_service.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class IndividualService {

    private static final String PERSON_NOT_FOUND_MESSAGE = "Individual not found by id=[%s]";
    private static final String EMAIL_ALREADY_EXISTS_MESSAGE = "Персона с таким email уже существует";

    private final IndividualRepository individualRepository;
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final IndividualMapper individualMapper;

    @Transactional
    public IndividualWriteResponseDto register(IndividualWriteDto individualWriteDto) {
        var ind = individualMapper.to(individualWriteDto);
        checkExistIndividualByEmail(individualWriteDto.getEmail());
        individualRepository.save(ind);
        log.info(">> - register: Individual: [{}]",  ind.getUser().getEmail());
        return new IndividualWriteResponseDto(ind.getId().toString());
    }

    public IndividualPageDto findByEmails(List<String> emails) {
        var ind = individualRepository.findAllByEmails(emails);
        var from = individualMapper.from(ind);
        var individualPageDto = new IndividualPageDto();
        individualPageDto.setItems(from);
        return individualPageDto;
    }

    public IndividualDto findById(UUID id) {
        var ind = individualRepository.findActiveById(id).orElseThrow(() -> notFound(id));
        log.info(">> - findById: Individual: [{}]",  ind.getUser().getEmail());
        return individualMapper.from(ind);
    }

    @Transactional
    public void softDelete(UUID id) {

        var ind = individualRepository.findActiveById(id).orElseThrow(() -> notFound(id));
        var user = ind.getUser();
        var userAddress = user.getAddress();
        individualRepository.softDelete(id);
        userRepository.softDelete(ind.getUser().getId());
        if (userAddress != null) addressRepository.softDelete(ind.getUser().getAddress().getId());

        log.info(">> - softDelete: individual with id=[{}] success",  id);
    }

    @Transactional
    public void hardDelete(UUID id) {
        var ind = individualRepository.findAnyById(id).orElseThrow(() -> notFound(id));
        individualRepository.deleteById(ind.getId());
        log.info(">> - hardDelete: individual with id=[{}]",  id);
    }

    @Transactional
    public IndividualWriteResponseDto update(UUID id, IndividualUpdateDto updateDto) {
        var individual = individualRepository.findActiveById(id).orElseThrow(() -> notFound(id));
        String newEmail = updateDto.getEmail();
        if (newEmail != null && !newEmail.equals(individual.getUser().getEmail())) {
            individualRepository.existByEmailExcludingId(newEmail, individual.getId())
                    .ifPresent(existing -> {
                        throw new PersonExistException(EMAIL_ALREADY_EXISTS_MESSAGE);
                    });
        }
        individualMapper.update(individual, updateDto);
        individualRepository.save(individual);
        return new IndividualWriteResponseDto(individual.getId().toString());
    }

    public void checkExistIndividualByEmail(String email) {
        if (individualRepository.existByEmail(email).isPresent()) {
            throw new PersonExistException(EMAIL_ALREADY_EXISTS_MESSAGE);
        }
    }

    private NotFoundException notFound(UUID id) {
        return new NotFoundException(PERSON_NOT_FOUND_MESSAGE, id.toString());
    }
}
