package com.school.management.dto;

import com.school.management.entity.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Create attendance for one student on one date.
 * `sectionId` must match the student's section. `subjectId` optional.
 * `status` optional -> defaults to PRESENT. Invalid status -> 400.
 */
public record AttendanceRequest(

        @NotNull(message = "Student id is required")
        Long studentId,

        @NotNull(message = "Section id is required")
        Long sectionId,

        Long subjectId,

        @NotNull(message = "Attendance date is required")
        @PastOrPresent(message = "Attendance date cannot be in the future")
        LocalDate attendanceDate,

        AttendanceStatus status,

        @Size(max = 2000, message = "Remarks must be at most 2000 characters")
        String remarks
) {
}
