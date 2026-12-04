package com.school.management.dto;

import java.time.LocalDateTime;

/**
 * Public user profile. The BCrypt password hash is NEVER exposed.
 */
public record UserResponse(
        Long id,
        String username,
        String email,
        String role,
        boolean active,
        LocalDateTime createdAt
) {
}
