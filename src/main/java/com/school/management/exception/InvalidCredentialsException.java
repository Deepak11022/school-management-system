package com.school.management.exception;

/**
 * Thrown when login credentials are invalid or the account is inactive.
 * Mapped to HTTP 401, without revealing which part failed.
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException(String message) {
        super(message);
    }
}
