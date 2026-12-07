package com.school.management.dto;

import java.time.LocalDate;

public record PendingFeeResponse(
        Long feeAssignmentId, Long studentId, String studentName, String admissionNumber,
        Long classId, String className, Long sectionId, String sectionName,
        String feeStructureName, String period, LocalDate dueDate,
        Long assignedAmountMinorUnits, Long collectedMinorUnits, Long balanceMinorUnits, String currency
) {
}
