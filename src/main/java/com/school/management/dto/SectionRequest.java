package com.school.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Incoming data for creating or updating a section.
 */
public record SectionRequest(

        @NotNull(message = "Class id is required")
        Long classId,

        @NotBlank(message = "Section name is required")
        @Size(max = 20, message = "Section name must be at most 20 characters")
        String sectionName
) {
}
