package com.school.management.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record ExamSubjectResponse(
        Long id, Long examinationId, Long subjectId, String subjectName, String subjectCode,
        LocalDate examDate, LocalTime startTime, LocalTime endTime, Integer durationMinutes,
        BigDecimal maxMarks, BigDecimal passMarks, String room, String remarks,
        LocalDateTime createdAt, LocalDateTime updatedAt, Long version
) {
}
