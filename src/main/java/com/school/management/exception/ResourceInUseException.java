package com.school.management.exception;

/**
 * Thrown when a record cannot be deleted because other records depend on it.
 * Example: deleting a class that still has sections.
 */
public class ResourceInUseException extends RuntimeException {

    public ResourceInUseException(String message) {
        super(message);
    }
}
