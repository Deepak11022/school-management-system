package com.school.management.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Single mark entry. isAbsent=true REQUIRES marksObtained==null. */
public record MarkEntryRequest(
        @NotNull Long studentId,
        Boolean isAbsent,
        @DecimalMin("0") @DecimalMax("999999") BigDecimal marksObtained,
        @Size(max = 500) String remarks
) {
}
