package com.school.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Incoming data for creating or updating a class.
 * Validation annotations are checked automatically by @Valid in the controller.
 */
public record SchoolClassRequest(

        @NotBlank(message = "Class name is required")
        @Size(max = 50, message = "Class name must be at most 50 characters")
        String className
) {
}
