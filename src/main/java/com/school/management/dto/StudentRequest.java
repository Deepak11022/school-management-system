package com.school.management.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Incoming data for creating or updating a student.
 * Validation annotations are checked automatically by @Valid in the controller.
 * sectionId and userId are optional; when supplied they must reference
 * existing records. sectionId assigns the student to a class section.
 */
public record StudentRequest(

        @NotBlank(message = "Admission number is required")
        @Size(max = 50, message = "Admission number must be at most 50 characters")
        String admissionNumber,

        @Size(max = 50, message = "Roll number must be at most 50 characters")
        String rollNumber,

        @NotBlank(message = "First name is required")
        @Size(max = 100, message = "First name must be at most 100 characters")
        String firstName,

        @Size(max = 100, message = "Last name must be at most 100 characters")
        String lastName,

        LocalDate dateOfBirth,

        @Size(max = 20, message = "Gender must be at most 20 characters")
        String gender,

        @Size(max = 150, message = "Father name must be at most 150 characters")
        String fatherName,

        @Size(max = 150, message = "Mother name must be at most 150 characters")
        String motherName,

        LocalDate admissionDate,

        @Size(max = 15, message = "Phone must be at most 15 characters")
        String phone,

        @Email(message = "Email must be valid")
        @Size(max = 150, message = "Email must be at most 150 characters")
        String email,

        String address,

        Long sectionId,

        Long academicYearId,

        @Size(max = 150, message = "Guardian name must be at most 150 characters")
        String guardianName,

        @Size(max = 15, message = "Guardian phone must be at most 15 characters")
        String guardianPhone,

        Long userId
) {
}
