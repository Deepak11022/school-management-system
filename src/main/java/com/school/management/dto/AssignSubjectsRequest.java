package com.school.management.dto;

import java.util.List;

/**
 * Replace-all assignment of subjects to a teacher. Empty/null list clears.
 */
public record AssignSubjectsRequest(List<Long> subjectIds) {
}
