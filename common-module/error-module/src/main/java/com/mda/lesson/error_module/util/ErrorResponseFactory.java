package com.mda.lesson.error_module.util;

import com.mda.lesson.error_module.dto.ErrorResponseDto;
import com.mda.lesson.error_module.dto.FieldErrorResponseDto;
import jakarta.validation.ConstraintViolation;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class ErrorResponseFactory {
    public ErrorResponseDto build(
            HttpStatus status,
            String message,
            String path,
            List<FieldErrorResponseDto> fieldErrors
    ) {
        return ErrorResponseDto.builder()
                .timestamp(LocalDateTime.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(path)
                .fieldErrors(fieldErrors)
                .build();
    }

    public List<FieldErrorResponseDto> fromRuntimeException(RuntimeException exception) {
        List<FieldErrorResponseDto> fieldErrors = new ArrayList<>();
        FieldErrorResponseDto fieldErrorResponseDto = new FieldErrorResponseDto();
        fieldErrorResponseDto.setMessage(exception.getMessage());
        fieldErrors.add(fieldErrorResponseDto);
        return fieldErrors;
    }

    public List<FieldErrorResponseDto> fromBindingErrors(List<FieldError> errors) {
        return errors.stream()
                .map(e -> new FieldErrorResponseDto(
                        e.getField(),
                        e.getDefaultMessage()
                ))
                .toList();
    }

    public List<FieldErrorResponseDto> fromConstraintViolations(
            Set<ConstraintViolation<?>> violations
    ) {
        return violations.stream()
                .map(v -> new FieldErrorResponseDto(
                        extractField(v.getPropertyPath().toString()),
                        v.getMessage()
                ))
                .toList();
    }

    private String extractField(String path) {
        String[] parts = path.split("\\.");
        return parts[parts.length - 1];
    }
}
