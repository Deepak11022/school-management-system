package com.school.management.dto;

import com.school.management.entity.PaymentDirection;
import com.school.management.entity.PaymentMethod;
import com.school.management.entity.PaymentType;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Append-only transaction. No passwordHash; no sensitive internals. */
public record PaymentResponse(
        Long id, Long feeAssignmentId, Long studentId, Long amountMinorUnits, String currency,
        PaymentType paymentType, PaymentDirection direction, LocalDate paidOn, PaymentMethod method,
        String externalReference, String idempotencyKey, Long recordedByUserId, String recordedByUsername,
        Long reversesPaymentId, String reason, LocalDateTime createdAt, Long version
) {
}
