package com.school.management.exception;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * The standard JSON shape for every API error.
 */
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
}
