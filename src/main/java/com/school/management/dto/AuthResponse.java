package com.school.management.dto;

/**
 * Returned by POST /api/auth/login. Contains the JWT access token
 * and the public profile. Send the token as "Authorization: Bearer <token>".
 */
public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserResponse user
) {
}
