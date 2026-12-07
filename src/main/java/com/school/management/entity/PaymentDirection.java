package com.school.management.entity;

/**
 * Explicit effect on AMOUNT COLLECTED. Avoids ambiguous transaction signs.
 * (PAYMENT => INCREASE_COLLECTED; REFUND => DECREASE_COLLECTED;
 *  ADJUSTMENT => explicitly chosen by admin.)
 */
public enum PaymentDirection {
    /** +amount toward collected. */
    INCREASE_COLLECTED,
    /** -amount from collected. */
    DECREASE_COLLECTED
}
