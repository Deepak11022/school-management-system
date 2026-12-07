package com.school.management.dto;

import java.math.BigDecimal;

public record GradeRuleResponse(
        Long id, Long academicYearId, BigDecimal minPercentage, BigDecimal maxPercentage,
        String grade, BigDecimal gradePoint, boolean isPass, Long version
) {
}
