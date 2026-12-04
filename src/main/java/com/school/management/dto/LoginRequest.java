package com.school.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Login payload. `username` accepts either the username or the email address.
 */
public record LoginRequest(

        @NotBlank(message = "Username or email is required")
        @Size(max = 150, message = "Username or email must be at most 150 characters")
        String username,

        @NotBlank(message = "Password is required")
        String password
) {
}
