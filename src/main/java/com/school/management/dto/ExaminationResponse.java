package com.school.management.dto;

import com.school.management.entity.ExamStatus;
import com.school.management.entity.ExamType;

import java.time.LocalDateTime;

public record ExaminationResponse(
        Long id, String name, String code, ExamType examType,
        Long academicYearId, String academicYearLabel,
        Long classId, String className, Long sectionId, String sectionName,
        ExamStatus status, LocalDateTime publishedAt, LocalDateTime createdAt, LocalDateTime updatedAt, Long version
) {
}
