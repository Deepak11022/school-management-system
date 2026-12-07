package com.school.management.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StudentMarkResponse(
        Long id, Long examSubjectId, Long examinationId, String examinationName,
        Long subjectId, String subjectName, Long studentId, String studentName, String admissionNumber,
        BigDecimal marksObtained, BigDecimal maxMarks, BigDecimal passMarks, boolean absent,
        String grade, boolean passed, String remarks, LocalDateTime enteredAt, LocalDateTime publishedAt, Long version
) {
}
