package com.school.management.entity;

/**
 * Approved statuses.
 * PENDING / PARTIAL / PAID / OVERDUE / CANCELLED / WAIVED.
 *
 * NOTE: OVERDUE is DERIVED (outstanding balance > 0 AND due_date < today);
 * it is never an independent amount and is not treated as a payment.
 * PAID means effective assigned - collected <= 0 (not over-payable).
 * WAIVED -> effective assigned treated as satisfied (balance 0).
 * CANCELLED -> assignment void; excluded from dues/collected.
 */
public enum FeeAssignmentStatus {
    PENDING, PARTIAL, PAID, OVERDUE, CANCELLED, WAIVED
}
