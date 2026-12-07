package com.school.management.dto;

import com.school.management.entity.ExamParticipationStatus;

public record ExamParticipationResponse(
        Long id, Long examSubjectId, Long studentId, String studentName, String admissionNumber,
        ExamParticipationStatus status
) {
}
