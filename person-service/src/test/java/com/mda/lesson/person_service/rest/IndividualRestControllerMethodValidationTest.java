package com.mda.lesson.person_service.rest;

import com.mda.lesson.person_service.service.IndividualService;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.Mockito.mock;

class IndividualRestControllerMethodValidationTest {

    @Test
    void methodValidationMetadataForFindAllByEmailIsValid() throws Exception {
        var controller = new IndividualRestControllerV1(mock(IndividualService.class));

        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var executableValidator = factory.getValidator().forExecutables();

            assertThatNoException().isThrownBy(() -> executableValidator.validateParameters(
                    controller,
                    IndividualRestControllerV1.class.getMethod("findAllByEmail", List.class),
                    new Object[]{List.of("ivan.petrov@example.com")}));

            var violations = executableValidator.validateParameters(
                    controller,
                    IndividualRestControllerV1.class.getMethod("findAllByEmail", List.class),
                    new Object[]{List.of("not-an-email")});

            assertThat(violations).isNotEmpty();
        }
    }
}
