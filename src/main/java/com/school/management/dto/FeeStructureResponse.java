package com.school.management.dto;

import com.school.management.entity.FeeFrequency;
import com.school.management.entity.FeeType;

import java.time.LocalDateTime;

/** No secrets; amount in integer minor units; INR. */
public record FeeStructureResponse(
        Long id, String name, FeeType feeType, Long amountMinorUnits, String currency,
        FeeFrequency frequency, Long schoolClassId, String className, Long sectionId, String sectionName,
        Integer dueDateOffsetDays, boolean active, LocalDateTime createdAt, LocalDateTime updatedAt, Long version
) {
}
