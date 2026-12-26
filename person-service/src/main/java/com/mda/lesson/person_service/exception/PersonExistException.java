package com.mda.lesson.person_service.exception;

public class PersonExistException extends RuntimeException {
    public PersonExistException(String message, Object... args) {
        super(String.format(message, args));
    }
}
