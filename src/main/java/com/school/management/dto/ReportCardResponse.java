package com.school.management.dto;

import java.math.BigDecimal;
import java.util.List;

/** Derived read model; no stored table. */
public record ReportCardResponse(
        Long studentId, String studentName, String admissionNumber,
        Long academicYearId, String academicYearLabel, Long classId, String className, String sectionName,
        BigDecimal totalMarksObtained, BigDecimal totalMaxMarks, BigDecimal percentage, String grade, boolean passed,
        List<ResultResponse> examinations
) {
}
