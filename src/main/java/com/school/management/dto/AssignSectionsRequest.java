package com.school.management.dto;

import java.util.List;

/**
 * Replace-all assignment of sections to a teacher. Empty/null list clears.
 */
public record AssignSectionsRequest(List<Long> sectionIds) {
}
