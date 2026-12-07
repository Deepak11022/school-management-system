package com.school.management.dto;

import java.time.LocalDate;

public record OverdueFeeResponse(
        Long feeAssignmentId, Long studentId, String studentName, String admissionNumber,
        Long classId, String className, Long sectionId, String sectionName,
        String feeStructureName, String period, LocalDate dueDate, long daysOverdue,
        Long assignedAmountMinorUnits, Long collectedMinorUnits, Long balanceMinorUnits, String currency
) {
}
