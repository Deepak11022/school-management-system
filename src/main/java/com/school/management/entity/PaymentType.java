package com.school.management.entity;

/**
 * Append-only transaction type. Amount is always strictly positive;
 * the SIGN is carried explicitly by `direction`, never ambiguous.
 *
 * - PAYMENT     -> increases amount collected (+amount)
 * - REFUND      -> decreases amount collected (-amount)  [money returned to payer]
 * - ADJUSTMENT  -> explicit `direction`; increases or decreases amount collected
 */
public enum PaymentType {
    PAYMENT, REFUND, ADJUSTMENT
}
