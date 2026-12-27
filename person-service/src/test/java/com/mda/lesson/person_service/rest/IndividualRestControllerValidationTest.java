package com.mda.lesson.person_service.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.mda.lesson.error_module.exception.NotFoundException;
import com.mda.lesson.error_module.rest.GlobalExceptionHandler;
import com.mda.lesson.error_module.util.ErrorResponseFactory;
import com.mda.lesson.person.api.PersonApi;
import com.mda.lesson.person.dto.IndividualUpdateDto;
import com.mda.lesson.person.dto.IndividualWriteDto;
import com.mda.lesson.person_service.exception.PersonException;
import com.mda.lesson.person_service.service.IndividualService;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.method.MethodValidationResult;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class IndividualRestControllerValidationTest {

    private static final UUID PERSON_ID = UUID.fromString("8a3d6f38-3f7e-4d7e-8f5a-8a09f3b8f111");

    private final ObjectMapper objectMapper = new ObjectMapper();

    private IndividualService individualService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        individualService = mock(IndividualService.class);
        var controller = new IndividualRestControllerV1(individualService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(
                        new LocalExceptionHandler(),
                        new GlobalExceptionHandler(new ErrorResponseFactory()))
                .build();
    }

    @ParameterizedTest
    @ValueSource(strings = {"firstName", "lastName", "email", "passport_number", "phone_number", "address"})
    void registrationRejectsMissingRequiredField(String field) throws Exception {
        ObjectNode body = validRegistrationBody();
        body.remove(field);

        mockMvc.perform(post("/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem(dtoFieldName(field))));

        verifyNoInteractions(individualService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"firstName", "lastName", "passport_number", "phone_number"})
    void registrationRejectsBlankRequiredField(String field) throws Exception {
        ObjectNode body = validRegistrationBody();
        body.put(field, "");

        mockMvc.perform(post("/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem(dtoFieldName(field))));

        verifyNoInteractions(individualService);
    }

    @Test
    void registrationRejectsInvalidEmail() throws Exception {
        ObjectNode body = validRegistrationBody();
        body.put("email", "not-an-email");

        mockMvc.perform(post("/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("email")));

        verifyNoInteractions(individualService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"address", "zip_code", "city", "country_code"})
    void registrationRejectsMissingRequiredAddressField(String field) throws Exception {
        ObjectNode body = validRegistrationBody();
        ((ObjectNode) body.get("address")).remove(field);

        mockMvc.perform(post("/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem(addressFieldName(field))));

        verifyNoInteractions(individualService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"address", "zip_code", "city", "country_code"})
    void registrationRejectsBlankRequiredAddressField(String field) throws Exception {
        ObjectNode body = validRegistrationBody();
        ((ObjectNode) body.get("address")).put(field, "");

        mockMvc.perform(post("/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem(addressFieldName(field))));

        verifyNoInteractions(individualService);
    }

    @Test
    void registrationAcceptsValidRequestWithoutAge() throws Exception {
        mockMvc.perform(post("/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRegistrationBody())))
                .andExpect(status().isCreated());

        ArgumentCaptor<IndividualWriteDto> captor = ArgumentCaptor.forClass(IndividualWriteDto.class);
        verify(individualService).register(captor.capture());
        assertThat(captor.getValue().getAge()).isNull();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 150})
    void registrationAcceptsAgeWithinRange(int age) throws Exception {
        ObjectNode body = validRegistrationBody();
        body.put("age", age);

        mockMvc.perform(post("/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());

        ArgumentCaptor<IndividualWriteDto> captor = ArgumentCaptor.forClass(IndividualWriteDto.class);
        verify(individualService).register(captor.capture());
        assertThat(captor.getValue().getAge()).isEqualTo(age);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 151})
    void registrationRejectsAgeOutsideRange(int age) throws Exception {
        ObjectNode body = validRegistrationBody();
        body.put("age", age);

        mockMvc.perform(post("/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("age")));

        verifyNoInteractions(individualService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"firstName", "lastName", "email", "passport_number", "phone_number"})
    void updateRejectsMissingRequiredField(String field) throws Exception {
        ObjectNode body = validUpdateBody();
        body.remove(field);

        mockMvc.perform(put("/v1/persons/{id}", PERSON_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem(dtoFieldName(field))));

        verifyNoInteractions(individualService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"firstName", "lastName", "passport_number", "phone_number"})
    void updateRejectsBlankRequiredField(String field) throws Exception {
        ObjectNode body = validUpdateBody();
        body.put(field, "");

        mockMvc.perform(put("/v1/persons/{id}", PERSON_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem(dtoFieldName(field))));

        verifyNoInteractions(individualService);
    }

    @Test
    void updateRejectsInvalidEmail() throws Exception {
        ObjectNode body = validUpdateBody();
        body.put("email", "not-an-email");

        mockMvc.perform(put("/v1/persons/{id}", PERSON_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("email")));

        verifyNoInteractions(individualService);
    }

    @Test
    void updateAcceptsRequestWithoutAddress() throws Exception {
        ObjectNode body = validUpdateBody();
        body.remove("address");

        mockMvc.perform(put("/v1/persons/{id}", PERSON_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());

        ArgumentCaptor<IndividualUpdateDto> captor = ArgumentCaptor.forClass(IndividualUpdateDto.class);
        verify(individualService).update(eq(PERSON_ID), captor.capture());
        assertThat(captor.getValue().getAddress()).isNull();
        assertThat(captor.getValue().getAge()).isNull();
    }

    @Test
    void updateAcceptsAddressWhenAllFieldsArePresent() throws Exception {
        mockMvc.perform(put("/v1/persons/{id}", PERSON_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateBody())))
                .andExpect(status().isCreated());

        ArgumentCaptor<IndividualUpdateDto> captor = ArgumentCaptor.forClass(IndividualUpdateDto.class);
        verify(individualService).update(eq(PERSON_ID), captor.capture());
        assertThat(captor.getValue().getAddress()).isNotNull();
        assertThat(captor.getValue().getAddress().getCountryCode()).isEqualTo("RUS");
    }

    @ParameterizedTest
    @ValueSource(strings = {"address", "zip_code", "city", "country_code"})
    void updateRejectsMissingRequiredAddressField(String field) throws Exception {
        ObjectNode body = validUpdateBody();
        ((ObjectNode) body.get("address")).remove(field);

        mockMvc.perform(put("/v1/persons/{id}", PERSON_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem(addressFieldName(field))));

        verifyNoInteractions(individualService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"address", "zip_code", "city", "country_code"})
    void updateRejectsBlankRequiredAddressField(String field) throws Exception {
        ObjectNode body = validUpdateBody();
        ((ObjectNode) body.get("address")).put(field, "");

        mockMvc.perform(put("/v1/persons/{id}", PERSON_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem(addressFieldName(field))));

        verifyNoInteractions(individualService);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 151})
    void updateRejectsAgeOutsideRange(int age) throws Exception {
        ObjectNode body = validUpdateBody();
        body.put("age", age);

        mockMvc.perform(put("/v1/persons/{id}", PERSON_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("age")));

        verifyNoInteractions(individualService);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 150})
    void updateAcceptsAgeWithinRange(int age) throws Exception {
        ObjectNode body = validUpdateBody();
        body.put("age", age);

        mockMvc.perform(put("/v1/persons/{id}", PERSON_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());

        ArgumentCaptor<IndividualUpdateDto> captor = ArgumentCaptor.forClass(IndividualUpdateDto.class);
        verify(individualService).update(eq(PERSON_ID), captor.capture());
        assertThat(captor.getValue().getAge()).isEqualTo(age);
    }

    @Test
    void registrationRejectsEmptyEmail() throws Exception {
        ObjectNode body = validRegistrationBody();
        body.put("email", "");

        mockMvc.perform(post("/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("email")));

        verifyNoInteractions(individualService);
    }

    @Test
    void updateRejectsEmptyEmail() throws Exception {
        ObjectNode body = validUpdateBody();
        body.put("email", "");

        mockMvc.perform(put("/v1/persons/{id}", PERSON_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("email")));

        verifyNoInteractions(individualService);
    }

    @Test
    void registrationRejectsTooLongFirstName() throws Exception {
        ObjectNode body = validRegistrationBody();
        body.put("firstName", "I".repeat(65));

        mockMvc.perform(post("/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("firstName")));

        verifyNoInteractions(individualService);
    }

    @Test
    void updateRejectsTooLongLastName() throws Exception {
        ObjectNode body = validUpdateBody();
        body.put("lastName", "P".repeat(65));

        mockMvc.perform(put("/v1/persons/{id}", PERSON_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("lastName")));

        verifyNoInteractions(individualService);
    }

    @Test
    void getByNonExistentIdReturnsNotFound() throws Exception {
        when(individualService.findById(PERSON_ID))
                .thenThrow(new NotFoundException("Individual not found by id=[%s]", PERSON_ID));

        mockMvc.perform(get("/v1/persons/{id}", PERSON_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Персона не найдена"));
    }

    @Test
    void getByInvalidUuidReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/v1/persons/{id}", "not-a-valid-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(individualService);
    }

    @Test
    void constraintViolationFromQueryValidationReturnsBadRequest() throws Exception {
        var controller = new IndividualRestControllerV1(individualService);
        var method = PersonApi.class.getMethod("findAllByEmail", List.class);
        ConstraintViolationException exception;
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var violations = factory.getValidator()
                    .forExecutables()
                    .validateParameters(controller, method, new Object[]{List.of("invalid-email")});
            exception = new ConstraintViolationException(violations);
        }

        ResponseEntity<com.mda.lesson.error_module.dto.ErrorResponseDto> response =
                new LocalExceptionHandler().handleConstraintViolation(exception);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getFieldErrors())
                .anySatisfy(fieldError -> {
                    assertThat(fieldError.getField()).isEqualTo("email");
                    assertThat(fieldError.getMessage()).isNotBlank();
                });
    }

    @Test
    void invalidEmailQueryHandlerReturnsBadRequest() throws Exception {
        var controller = new IndividualRestControllerV1(individualService);
        var method = PersonApi.class.getMethod("findAllByEmail", List.class);
        var parameter = new MethodParameter(method, 0);
        var message = new DefaultMessageSourceResolvable(
                new String[]{"Email"},
                "должно иметь формат адреса электронной почты");
        var parameterResult = new ParameterValidationResult(
                parameter,
                List.of("invalid-email"),
                List.of(message));
        var validationResult = MethodValidationResult.create(
                controller,
                method,
                List.of(parameterResult));
        var exception = new HandlerMethodValidationException(validationResult);

        ResponseEntity<com.mda.lesson.error_module.dto.ErrorResponseDto> response =
                new LocalExceptionHandler().handleMethodValidation(exception);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getFieldErrors())
                .anySatisfy(fieldError -> {
                    assertThat(fieldError.getField()).isEqualTo("email");
                    assertThat(fieldError.getMessage()).contains("адреса электронной почты");
                });
    }

    @Test
    void unknownCountryCodeMapsToBadRequest() throws Exception {
        when(individualService.register(any(IndividualWriteDto.class)))
                .thenThrow(new PersonException("Недопустимый код страны: [RU]"));

        mockMvc.perform(post("/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRegistrationBody())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Недопустимый код страны: [RU]"));
    }

    @Test
    void softDeleteReturnsOk() throws Exception {
        mockMvc.perform(delete("/v1/persons/{id}", PERSON_ID))
                .andExpect(status().isOk());

        verify(individualService).softDelete(PERSON_ID);
    }

    @Test
    void hardDeleteReturnsOk() throws Exception {
        mockMvc.perform(delete("/v1/persons/compensate-registration/{id}", PERSON_ID))
                .andExpect(status().isOk());

        verify(individualService).hardDelete(PERSON_ID);
    }

    private ObjectNode validRegistrationBody() {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("firstName", "Ivan");
        body.put("lastName", "Petrov");
        body.put("email", "ivan.petrov@example.com");
        body.put("passport_number", "4510 123456");
        body.put("phone_number", "+79990001122");
        body.set("address", validAddress());
        return body;
    }

    private ObjectNode validUpdateBody() {
        return validRegistrationBody();
    }

    private ObjectNode validAddress() {
        ObjectNode address = objectMapper.createObjectNode();
        address.put("address", "Tverskaya st. 1");
        address.put("zip_code", "125009");
        address.put("city", "Moscow");
        address.put("country_code", "RUS");
        return address;
    }

    private static String dtoFieldName(String jsonField) {
        return switch (jsonField) {
            case "passport_number" -> "passportNumber";
            case "phone_number" -> "phoneNumber";
            default -> jsonField;
        };
    }

    private static String addressFieldName(String jsonField) {
        return switch (jsonField) {
            case "zip_code" -> "address.zipCode";
            case "country_code" -> "address.countryCode";
            default -> "address." + jsonField;
        };
    }
}
