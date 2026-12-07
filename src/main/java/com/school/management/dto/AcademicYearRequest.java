package com.school.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record AcademicYearRequest(
        @NotBlank @Pattern(regexp = "[0-9]{4}-[0-9]{4}", message = "Label must be YYYY-YYYY") @Size(max = 20) String label,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        Boolean active
) {
}
