package com.school.management.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Public registration payload. NOTE: there is intentionally NO role field.
 * Public registration always creates a STUDENT account; privileged roles
 * (ADMIN/TEACHER) are never accepted from unauthenticated callers, and any
 * "role" in the JSON body is ignored. Admins assign roles through admin
 * tooling / DB seeding, not through this endpoint.
 */
public record RegisterRequest(

        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 100, message = "Username must be between 3 and 100 characters")
        String username,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid email address")
        @Size(max = 150, message = "Email must be at most 150 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
        String password
) {
}
