package com.school.management.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record BulkMarksRequest(
        @NotNull Long examSubjectId,
        @NotEmpty @Valid List<MarkEntryRequest> entries
) {
}
