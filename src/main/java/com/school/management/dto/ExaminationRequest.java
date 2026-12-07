package com.school.management.dto;

import com.school.management.entity.ExamStatus;
import com.school.management.entity.ExamType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ExaminationRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{2,50}") @Size(max = 50) String code,
        @NotNull ExamType examType,
        @NotNull Long academicYearId,
        @NotNull Long classId,
        Long sectionId,
        ExamStatus status,
        String remarks
) {
}
