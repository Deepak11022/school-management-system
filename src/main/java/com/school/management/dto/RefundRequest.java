package com.school.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Refund: new append-only DECREASE_COLLECTED transaction. Strictly positive amount. */
public record RefundRequest(

        @NotNull(message = "Amount is required") @Positive(message = "Amount must be strictly positive (integer minor units)") Long amountMinorUnits,
        @NotNull(message = "Refund date is required") @PastOrPresent LocalDate paidOn,
        @NotBlank(message = "Idempotency key is required") @Size(max = 100) String idempotencyKey,
        @Size(max = 500) String reason,
        Long reversesPaymentId
) {
}
