package com.school.management.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ResultResponse(
        Long studentId, String studentName, String admissionNumber,
        Long examinationId, String examinationName, Long academicYearId, String academicYearLabel,
        BigDecimal totalMarksObtained, BigDecimal totalMaxMarks, BigDecimal percentage,
        String grade, boolean passed, boolean published, LocalDateTime publishedAt,
        List<StudentMarkResponse> subjects
) {
}
