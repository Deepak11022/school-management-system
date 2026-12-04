package com.school.management.dto;

import com.school.management.entity.AttendanceStatus;
import jakarta.validation.constraints.Size;

/**
 * Update attendance. PUT = full replacement (use AttendanceRequest + id path);
 * PATCH = partial: any null field left unchanged. Cannot change student/date
 * to collide with another record -> 409. Student/section/subject/date
 * re-mapping is intentionally not exposed here; only status + remarks.
 */
public record AttendanceUpdateRequest(

        AttendanceStatus status,

        @Size(max = 2000, message = "Remarks must be at most 2000 characters")
        String remarks
) {
}
