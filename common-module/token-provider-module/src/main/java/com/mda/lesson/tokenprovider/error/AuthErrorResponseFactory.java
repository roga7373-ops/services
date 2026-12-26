package com.mda.lesson.tokenprovider.error;

import com.mda.lesson.tokenprovider.dto.ErrorResponseDto;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;

public final class AuthErrorResponseFactory {

    private AuthErrorResponseFactory() {
    }

    public static ErrorResponseDto create(HttpStatus status, String message, String path) {
        return new ErrorResponseDto(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                path,
                List.of()
        );
    }
}
