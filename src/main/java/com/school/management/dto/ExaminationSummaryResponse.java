package com.school.management.dto;

import java.math.BigDecimal;

public record ExaminationSummaryResponse(
        Long examinationId, String examinationName, int studentCount, BigDecimal averagePercentage,
        long passedCount, long failedCount, long absentCount, BigDecimal passPercentage
) {
}
