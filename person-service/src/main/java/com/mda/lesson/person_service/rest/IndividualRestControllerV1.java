package com.mda.lesson.person_service.rest;

import com.mda.lesson.error_module.rest.GlobalExceptionHandler;
import com.mda.lesson.person.api.PersonApi;
import com.mda.lesson.person.dto.IndividualDto;
import com.mda.lesson.person.dto.IndividualPageDto;
import com.mda.lesson.person.dto.IndividualUpdateDto;
import com.mda.lesson.person.dto.IndividualWriteDto;
import com.mda.lesson.person.dto.IndividualWriteResponseDto;
import com.mda.lesson.person_service.service.IndividualService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Validated
public class IndividualRestControllerV1 implements PersonApi {

    private final IndividualService individualService;

    @Override
    public ResponseEntity<Void> compensateRegistration(UUID id) {
        individualService.hardDelete(id);
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<Void> delete(UUID id) {
        individualService.softDelete(id);
        return ResponseEntity
                .status(204)
                .build();
    }

    @Override
    public ResponseEntity<IndividualPageDto> findAllByEmail(List<@Email String> email) {
        return ResponseEntity.ok(individualService.findByEmails(email));
    }

    @Override
    public ResponseEntity<IndividualDto> findById(UUID id) {
        return ResponseEntity.ok(individualService.findById(id));
    }

    @Override
    public ResponseEntity<IndividualWriteResponseDto> registration(@Valid @RequestBody IndividualWriteDto individualWriteDto) {
        return ResponseEntity.ok(individualService.register(individualWriteDto));
    }

    @Override
    public ResponseEntity<IndividualWriteResponseDto> update(UUID id, @Valid @RequestBody IndividualUpdateDto individualUpdateDto) {
        return ResponseEntity.ok(individualService.update(id, individualUpdateDto));
    }
}
