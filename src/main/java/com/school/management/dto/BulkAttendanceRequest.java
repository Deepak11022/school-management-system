package com.school.management.dto;

import com.school.management.entity.AttendanceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/**
 * Bulk-mark a whole roster for one section + date. Transactional all-or-nothing.
 * Rejects duplicate studentId entries in the same request -> 400.
 * `defaultStatus` applies when an entry omits `status`; overall default PRESENT.
 */
public record BulkAttendanceRequest(

        @NotNull(message = "Section id is required")
        Long sectionId,

        @NotNull(message = "Attendance date is required")
        @PastOrPresent(message = "Attendance date cannot be in the future")
        LocalDate attendanceDate,

        Long subjectId,

        AttendanceStatus defaultStatus,

        @NotEmpty(message = "At least one attendance entry is required")
        @Valid
        List<AttendanceEntry> entries
) {
    public record AttendanceEntry(
            @NotNull(message = "Student id is required")
            Long studentId,
            AttendanceStatus status,
            @Size(max = 2000, message = "Remarks must be at most 2000 characters")
            String remarks
    ) {
    }
}
