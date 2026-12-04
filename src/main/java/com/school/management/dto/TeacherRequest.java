package com.school.management.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Incoming data for creating/updating a teacher. Validation via @Valid.
 * NOTE: no `role`, no `active`, no `passwordHash`, no `id`, no
 * `sections`/`subjects` (assignments are separate admin endpoints).
 *
 * Authentication linkage (Step 5, admin-only, never public registration):
 * - userId: link an EXISTING users.id (must exist; not already linked). OR
 * - username + password (+userEmail): admin-create a linked `users` row with
 *   role TEACHER; password is BCrypt-hashed and NEVER returned.
 * Public /api/auth/register can never create ADMIN or TEACHER accounts.
 */
public record TeacherRequest(

        @NotBlank(message = "Employee id is required")
        @Size(max = 50, message = "Employee id must be at most 50 characters")
        String employeeId,

        @NotBlank(message = "First name is required")
        @Size(max = 100, message = "First name must be at most 100 characters")
        String firstName,

        @Size(max = 100, message = "Last name must be at most 100 characters")
        String lastName,

        @Email(message = "Email must be a valid email address")
        @Size(max = 150, message = "Email must be at most 150 characters")
        String email,

        @Size(max = 15, message = "Phone must be at most 15 characters")
        String phone,

        @Size(max = 150, message = "Qualification must be at most 150 characters")
        String qualification,

        LocalDate joiningDate,

        // ---- Step 5: link/create login account (admin-only) ----
        Long userId,

        @Size(min = 3, max = 100, message = "Username must be between 3 and 100 characters")
        String username,

        @Email(message = "User email must be a valid email address")
        @Size(max = 150, message = "User email must be at most 150 characters")
        String userEmail,

        @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
        String password
) {
}
