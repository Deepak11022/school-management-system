package com.school.management.dto;

import com.school.management.entity.PaymentDirection;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Adjustment: new append-only auditable transaction. Strictly positive amount;
 * EXPLICIT `direction` (INCREASE_COLLECTED / DECREASE_COLLECTED); no ambiguous signs.
 */
public record AdjustmentRequest(

        @NotNull(message = "Amount is required") @Positive(message = "Amount must be strictly positive (integer minor units)") Long amountMinorUnits,
        @NotNull(message = "Direction is required (INCREASE_COLLECTED or DECREASE_COLLECTED)") PaymentDirection direction,
        @NotNull(message = "Adjustment date is required") @PastOrPresent LocalDate paidOn,
        @NotBlank(message = "Idempotency key is required") @Size(max = 100) String idempotencyKey,
        @Size(max = 500) String reason,
        Long reversesPaymentId
) {
}
