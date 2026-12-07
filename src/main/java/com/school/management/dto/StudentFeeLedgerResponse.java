package com.school.management.dto;

import com.school.management.entity.FeeAssignmentStatus;

import java.time.LocalDate;
import java.util.List;

/**
 * StudentFeeLedger DERIVED read model for one assignment.
 * assigned = ORIGINAL assigned (+ append-only ADJUSTMENTs to assigned? see FeeCalculation).
 * collected = PAYMENT + REFUND + ADJUSTMENT with direction.
 * balance = effectiveAssigned - collected. INR minor units.
 */
public record StudentFeeLedgerResponse(
        Long feeAssignmentId, Long studentId, String studentName, String admissionNumber,
        Long feeStructureId, String feeStructureName, String period, LocalDate dueDate,
        Long assignedAmountMinorUnits, Long collectedMinorUnits, Long balanceMinorUnits,
        String currency, FeeAssignmentStatus status, boolean overdue,
        List<PaymentResponse> transactions
) {
}
