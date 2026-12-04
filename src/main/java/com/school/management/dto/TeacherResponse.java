package com.school.management.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Public teacher data. The BCrypt passwordHash is NEVER exposed; no login
 * credentials are returned. Only the optional linked user id.
 */
public record TeacherResponse(
        Long id,
        String employeeId,
        String firstName,
        String lastName,
        String email,
        String phone,
        String qualification,
        LocalDate joiningDate,
        boolean active,
        Long userId,
        List<Long> sectionIds,
        List<Long> subjectIds,
        LocalDateTime createdAt
) {
}
