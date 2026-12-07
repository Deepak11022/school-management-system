package com.school.management.dto;

import com.school.management.entity.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Normal payment. Strictly positive amount (integer minor units). Idempotency key required. */
public record PaymentRequest(

        @NotNull(message = "Fee assignment id is required") Long feeAssignmentId,
        @NotNull(message = "Amount is required") @Positive(message = "Amount must be strictly positive (integer minor units)") Long amountMinorUnits,
        @NotNull(message = "Payment date is required") @PastOrPresent(message = "Payment date cannot be in the future") LocalDate paidOn,
        @NotNull(message = "Payment method is required") PaymentMethod method,
        @Size(max = 100) String externalReference,
        @NotBlank(message = "Idempotency key is required") @Size(max = 100) String idempotencyKey,
        @Size(max = 500) String notes
) {
}
