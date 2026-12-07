package com.school.management.dto;

import com.school.management.entity.FeeAssignmentStatus;
import com.school.management.entity.FeePeriod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record FeeAssignmentRequest(

        @NotNull(message = "Student id is required") Long studentId,
        @NotNull(message = "Fee structure id is required") Long feeStructureId,
        @NotBlank(message = "Period is required")
        @Pattern(regexp = FeePeriod.PATTERN, message = "Invalid period format for frequency")
        @Size(max = 20) String period,
        @NotNull(message = "Assigned amount is required") @PositiveOrZero(message = "Assigned amount must be >= 0 (integer minor units)") Long assignedAmountMinorUnits,
        @NotNull(message = "Due date is required") LocalDate dueDate,
        FeeAssignmentStatus status,
        @Size(min = 3, max = 3) String currency
) {
}
