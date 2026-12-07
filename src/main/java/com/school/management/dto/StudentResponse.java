package com.school.management.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Outgoing student data. Only the fields the API should expose.
 * The section name is flattened so the frontend does not need a
 * second request to display it. Login details are never exposed;
 * only the optional linked user id is returned.
 */
public record StudentResponse(
        Long id,
        String admissionNumber,
        String rollNumber,
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        String gender,
        String fatherName,
        String motherName,
        LocalDate admissionDate,
        String phone,
        String email,
        String address,
        Long sectionId,
        String sectionName,
        Long academicYearId,
        String academicYearName,
        Long userId,
        String guardianName,
        String guardianPhone,
        LocalDateTime createdAt
) {
}
