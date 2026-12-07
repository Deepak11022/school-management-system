package com.school.management.dto;

import java.time.LocalDate;
import java.util.List;

/** Class-wise fee collection report. */
public record CollectionReportResponse(
        Long classId, String className, LocalDate from, LocalDate to,
        long totalAssignedMinorUnits, long totalCollectedMinorUnits, long totalOutstandingMinorUnits,
        long transactionCount, double collectionPercentage, List<FeeSummaryResponse> students
) {
}
