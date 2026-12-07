package com.school.management.dto;

import java.time.LocalDate;

/** Student-wise or section/class-wise fee summary. INR minor units. */
public record FeeSummaryResponse(
        Long scopeId, String scopeType, LocalDate from, LocalDate to,
        long totalAssignedMinorUnits, long totalCollectedMinorUnits, long totalOutstandingMinorUnits,
        long pendingCount, long partialCount, long paidCount, long overdueCount, long cancelledCount, long waivedCount,
        double collectionPercentage
) {
}
