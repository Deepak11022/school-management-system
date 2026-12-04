package com.school.management.dto;

import com.school.management.entity.AttendanceStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Outgoing attendance. No entity exposure; no passwordHash. */
public record AttendanceResponse(
        Long id,
        Long studentId,
        String studentName,
        String admissionNumber,
        Long sectionId,
        String sectionName,
        Long classId,
        String className,
        Long subjectId,
        String subjectName,
        Long markedByUserId,
        String markedByUsername,
        LocalDate attendanceDate,
        AttendanceStatus status,
        String remarks,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Long version
) {
}
