package com.school.management.dto;

/**
 * Outgoing class data. Only the fields the API should expose.
 */
public record SchoolClassResponse(
        Long id,
        String className
) {
}
