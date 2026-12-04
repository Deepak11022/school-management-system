package com.school.management.dto;

/**
 * Outgoing section data. The class name is flattened so the frontend
 * does not need a second request to display it.
 */
public record SectionResponse(
        Long id,
        String sectionName,
        Long classId,
        String className
) {
}
