package com.school.management.dto;

/**
 * Outgoing subject data.
 */
public record SubjectResponse(
        Long id,
        String subjectName,
        String subjectCode
) {
}
