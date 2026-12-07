package com.school.management.dto;

import com.school.management.entity.FeeFrequency;
import com.school.management.entity.FeeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record FeeStructureRequest(

        @NotBlank(message = "Name is required") @Size(max = 150) String name,
        @NotNull(message = "Fee type is required") FeeType feeType,
        @NotNull(message = "Amount is required") @PositiveOrZero(message = "Amount must be >= 0 (integer minor units)") Long amountMinorUnits,
        @NotNull @NotBlank(message = "Currency is required") @Size(min = 3, max = 3) String currency,
        @NotNull(message = "Frequency is required") FeeFrequency frequency,
        Long schoolClassId,
        Long sectionId,
        Integer dueDateOffsetDays,
        Boolean active
) {
}
