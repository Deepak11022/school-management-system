package com.school.management.dto;

import java.util.List;

/** Result of a bulk-mark. Transactional: if `failed` non-empty, nothing was saved. */
public record BulkAttendanceResultResponse(
        Long sectionId,
        java.time.LocalDate attendanceDate,
        int total,
        int marked,
        List<String> duplicates,
        List<String> failed
) {
}
