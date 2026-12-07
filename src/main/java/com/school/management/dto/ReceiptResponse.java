package com.school.management.dto;

import java.time.LocalDateTime;

/** Receipt linked to original payment; unique receipt number; snapshot. No secrets. */
public record ReceiptResponse(
        Long id, Long paymentId, String receiptNumber, LocalDateTime issuedAt,
        Long issuedByUserId, String pdfPath, String snapshot
) {
}
