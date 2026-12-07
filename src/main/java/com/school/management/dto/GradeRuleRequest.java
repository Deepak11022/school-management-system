package com.school.management.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record GradeRuleRequest(
        Long academicYearId,
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal minPercentage,
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal maxPercentage,
        @NotBlank @Size(max = 10) String grade,
        @DecimalMin("0") @DecimalMax("10") BigDecimal gradePoint,
        Boolean isPass
) {
}
