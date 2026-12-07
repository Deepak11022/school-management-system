package com.school.management.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record ExamSubjectRequest(
        @NotNull Long subjectId,
        @NotNull @FutureOrPresent LocalDate examDate,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @NotNull @Positive Integer durationMinutes,
        @NotNull @DecimalMin(value = "0.01") @DecimalMax("999999") BigDecimal maxMarks,
        @NotNull @DecimalMin("0") @DecimalMax("999999") BigDecimal passMarks,
        @Size(max = 50) String room,
        String remarks
) {
}
