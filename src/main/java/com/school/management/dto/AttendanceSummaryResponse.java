package com.school.management.dto;

import java.time.LocalDate;

/**
 * Attendance counts + percentage.
 * Policy: PRESENT=1, LATE=1, HALF_DAY=0.5, ABSENT=0, EXCUSED=0, ON_LEAVE=0.
 * percentage = 100 * (present + late + 0.5*halfDay) / total; total = all records.
 */
public record AttendanceSummaryResponse(
        Long scopeId,
        String scopeType,
        LocalDate from,
        LocalDate to,
        long total,
        long present,
        long absent,
        long late,
        long excused,
        long halfDay,
        long onLeave,
        double attendancePercentage
) {
}
