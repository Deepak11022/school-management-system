package com.school.management.dto;

import com.school.management.entity.FeeAssignmentStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record FeeAssignmentResponse(
        Long id, Long studentId, String studentName, String admissionNumber,
        Long feeStructureId, String feeStructureName, String period,
        Long assignedAmountMinorUnits, String currency, LocalDate dueDate, FeeAssignmentStatus status,
        Long assignedByUserId, LocalDateTime createdAt, LocalDateTime updatedAt, Long version
) {
}
