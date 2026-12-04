package com.school.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Incoming data for creating or updating a subject.
 * subjectCode is optional, but if supplied it must be unique.
 */
public record SubjectRequest(

        @NotBlank(message = "Subject name is required")
        @Size(max = 100, message = "Subject name must be at most 100 characters")
        String subjectName,

        @Size(max = 30, message = "Subject code must be at most 30 characters")
        String subjectCode
) {
}
