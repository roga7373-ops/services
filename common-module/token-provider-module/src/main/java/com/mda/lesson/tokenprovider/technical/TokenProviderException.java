package com.mda.lesson.tokenprovider.technical;

public class TokenProviderException extends RuntimeException {

    public TokenProviderException(String message) {
        super(message);
    }

    public TokenProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
