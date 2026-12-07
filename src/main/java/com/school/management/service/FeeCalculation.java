package com.school.management.service;

import com.school.management.entity.FeeAssignment;
import com.school.management.entity.FeeAssignmentStatus;
import com.school.management.entity.Payment;
import com.school.management.entity.PaymentDirection;

import java.time.LocalDate;
import java.util.List;

/**
 * SINGLE AUTHORITATIVE BALANCE. Integer minor units. No blind summing.
 *
 *   assigned          = original assigned amount (FeeAssignment.assigned_amount_minor_units)
 *   effectiveAssigned = 0 if WAIVED; excluded if CANCELLED; else assigned
 *   collected         = sum over append-only Payment history of signed(p)
 *   balance           = effectiveAssigned - collected      (never negative; overpayment rejected at insert)
 *
 * signed(p):
 *   PAYMENT    -> +amount                                  (increases collected)
 *   REFUND     -> -amount                                  (decreases collected)
 *   ADJUSTMENT -> +amount if direction=INCREASE_COLLECTED else -amount   (explicit; not ambiguous)
 *
 * status (derived; `OVERDUE` derived, not an amount):
 *   CANCELLED -> CANCELLED; WAIVED -> WAIVED;
 *   balance<=0 -> PAID; 0<collected<effectiveAssigned -> PARTIAL; else PENDING
 *   + overdue = balance>0 && due_date <= today && not CANCELLED/WAIVED -> OVERDUE reported separately
 */
public final class FeeCalculation {

    private FeeCalculation() {}

    public record FeeBalance(
            long assignedMinorUnits, long collectedMinorUnits, long balanceMinorUnits,
            FeeAssignmentStatus status, boolean overdue, boolean excluded) {}

    public static long signedContribution(Payment p) {
        long amount = p.getAmountMinorUnits();
        return switch (p.getPaymentType()) {
            case PAYMENT -> amount;
            case REFUND -> -amount;
            case ADJUSTMENT -> p.getDirection() == PaymentDirection.INCREASE_COLLECTED ? amount : -amount;
        };
    }

    public static FeeBalance compute(FeeAssignment a, List<Payment> history, LocalDate today) {
        long assigned = a.getAssignedAmountMinorUnits() == null ? 0L : a.getAssignedAmountMinorUnits();
        FeeAssignmentStatus stored = a.getStatus();

        boolean cancelled = stored == FeeAssignmentStatus.CANCELLED;
        boolean waived = stored == FeeAssignmentStatus.WAIVED;

        if (cancelled) {
            return new FeeBalance(assigned, 0L, 0L, FeeAssignmentStatus.CANCELLED, false, true);
        }

        long collected = 0L;
        if (history != null) {
            for (Payment p : history) collected += signedContribution(p);
        }

        long effectiveAssigned = waived ? 0L : assigned;
        long balance = Math.max(0L, effectiveAssigned - collected);

        FeeAssignmentStatus status;
        if (waived) {
            status = FeeAssignmentStatus.WAIVED;
        } else if (balance <= 0L) {
            status = FeeAssignmentStatus.PAID;
        } else if (collected > 0L) {
            status = FeeAssignmentStatus.PARTIAL;
        } else {
            status = FeeAssignmentStatus.PENDING;
        }

        LocalDate due = a.getDueDate();
        // OVERDUE derived: outstanding balance > 0 AND due_date strictly BEFORE today.
        boolean overdue = !waived && balance > 0L && due != null && due.isBefore(today);

        return new FeeBalance(assigned, collected, balance, overdue && status != FeeAssignmentStatus.PAID
                ? FeeAssignmentStatus.OVERDUE : status, overdue, false);
    }
}
