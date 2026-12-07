package com.school.management.service;

import com.school.management.dto.AdjustmentRequest;
import com.school.management.dto.PaymentRequest;
import com.school.management.dto.PaymentResponse;
import com.school.management.dto.RefundRequest;
import com.school.management.entity.FeeAssignment;
import com.school.management.entity.FeeAssignmentStatus;
import com.school.management.entity.Payment;
import com.school.management.entity.PaymentDirection;
import com.school.management.entity.PaymentMethod;
import com.school.management.entity.PaymentType;
import com.school.management.entity.User;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.FeeAssignmentRepository;
import com.school.management.repository.PaymentRepository;
import com.school.management.repository.UserRepository;
import com.school.management.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * APPEND-ONLY payments. ADMIN-only. Concurrency-safe.
 * No UPDATE/DELETE of payments; corrections/refunds = new records.
 */
@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final FeeAssignmentRepository feeAssignmentRepository;
    private final UserRepository userRepository;
    private final ReceiptService receiptService;

    public PaymentService(PaymentRepository paymentRepository,
                          FeeAssignmentRepository feeAssignmentRepository,
                          UserRepository userRepository,
                          ReceiptService receiptService) {
        this.paymentRepository = paymentRepository;
        this.feeAssignmentRepository = feeAssignmentRepository;
        this.userRepository = userRepository;
        this.receiptService = receiptService;
    }

    // ---------- normal payment (full or partial) ----------

    @Transactional
    public PaymentResponse recordPayment(PaymentRequest request, UserPrincipal caller) {
        LocalDate today = LocalDate.now();
        requireNonFuture(request.paidOn());

        // 1) SERIALIZE FIRST: explicit MySQL SELECT ... FOR UPDATE. No ordinary
        // SELECT may precede this, so REPEATABLE READ has no stale snapshot yet.
        FeeAssignment assignment = lockAssignment(request.feeAssignmentId());
        ensurePayable(assignment);

        // 2) idempotency check INSIDE the locked transaction flow. DB UNIQUE on
        // idempotency_key is the backstop for races across different assignments.
        if (paymentRepository.existsByIdempotencyKey(request.idempotencyKey())) {
            throw new DuplicateResourceException("Duplicate payment (idempotency key already used): " + request.idempotencyKey());
        }

        // 3) CURRENT payment history: explicit FOR UPDATE reads latest committed
        // payments + gap-locks the assignment's payment range; the second
        // transaction waits, then sees the first committed payment.
        List<Payment> history = paymentRepository.findHistoryByAssignmentForUpdate(assignment.getId());
        FeeCalculation.FeeBalance before = FeeCalculation.compute(assignment, history, today);

        // OVERPAYMENT REJECTED (also holds under concurrency due to row lock + unique key + rollback)
        if (request.amountMinorUnits() > before.balanceMinorUnits()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,
                    "Overpayment rejected: amount " + request.amountMinorUnits() + " exceeds outstanding " + before.balanceMinorUnits());
        }

        Payment payment = new Payment();
        payment.setFeeAssignment(assignment);
        payment.setStudent(assignment.getStudent());
        payment.setAmountMinorUnits(request.amountMinorUnits());   // strictly positive (@Positive + CHECK)
        payment.setCurrency(assignment.getCurrency());
        payment.setPaymentType(PaymentType.PAYMENT);
        payment.setDirection(PaymentDirection.INCREASE_COLLECTED);
        payment.setPaidOn(request.paidOn());
        payment.setMethod(request.method());
        payment.setExternalReference(request.externalReference());
        payment.setIdempotencyKey(request.idempotencyKey());      // UNIQUE backstop
        payment.setRecordedBy(currentUser(caller));
        payment.setNotes(request.notes());

        payment = paymentRepository.saveAndFlush(payment);        // DB UNIQUE idempotency; same tx

        receiptService.issue(payment, caller);                    // rollback if receipt fails

        recomputeStatus(assignment, today);
        return toResponse(payment);
    }

    // ---------- refund (append-only DECREASE_COLLECTED) ----------

    @Transactional
    public PaymentResponse refund(Long paymentId, RefundRequest request, UserPrincipal caller) {
        LocalDate today = LocalDate.now();
        requireNonFuture(request.paidOn());

        Payment original = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment with id " + paymentId + " was not found"));
        if (original.getPaymentType() != PaymentType.PAYMENT) {
            throw new IllegalArgumentException("Refunds can only reference an original PAYMENT");
        }
        if (paymentRepository.existsByIdempotencyKey(request.idempotencyKey())) {
            throw new DuplicateResourceException("Duplicate transaction (idempotency key already used)");
        }

        FeeAssignment assignment = lockAssignment(original.getFeeAssignment().getId());
        List<Payment> history = paymentRepository.findHistoryByAssignmentForUpdate(assignment.getId());
        FeeCalculation.FeeBalance before = FeeCalculation.compute(assignment, history, today);

        // cannot refund more than currently collected
        if (request.amountMinorUnits() > before.collectedMinorUnits()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,
                    "Refund exceeds amount collected");
        }

        Payment refund = new Payment();
        refund.setFeeAssignment(assignment);
        refund.setStudent(assignment.getStudent());
        refund.setAmountMinorUnits(request.amountMinorUnits());   // strictly positive
        refund.setCurrency(assignment.getCurrency());
        refund.setPaymentType(PaymentType.REFUND);
        refund.setDirection(PaymentDirection.DECREASE_COLLECTED);
        refund.setPaidOn(request.paidOn());
        refund.setMethod(original.getMethod());
        refund.setIdempotencyKey(request.idempotencyKey());
        refund.setRecordedBy(currentUser(caller));
        refund.setReversesPayment(original);
        refund.setReason(request.reason());
        refund = paymentRepository.saveAndFlush(refund);
        // append-only: receipt is NOT re-issued for corrections (original payment receipt stays linked)

        recomputeStatus(assignment, today);
        return toResponse(refund);
    }

    // ---------- adjustment (append-only, explicit direction) ----------

    @Transactional
    public PaymentResponse adjustment(Long feeAssignmentId, AdjustmentRequest request, UserPrincipal caller) {
        LocalDate today = LocalDate.now();
        requireNonFuture(request.paidOn());

        if (paymentRepository.existsByIdempotencyKey(request.idempotencyKey())) {
            throw new DuplicateResourceException("Duplicate transaction (idempotency key already used)");
        }

        FeeAssignment assignment = lockAssignment(feeAssignmentId);
        ensurePayable(assignment);
        List<Payment> history = paymentRepository.findHistoryByAssignmentForUpdate(assignment.getId());
        FeeCalculation.FeeBalance before = FeeCalculation.compute(assignment, history, today);

        // reject adjustment that would drive collected negative or balance below zero
        if (request.direction() == PaymentDirection.DECREASE_COLLECTED
                && request.amountMinorUnits() > before.collectedMinorUnits()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,
                    "Adjustment would make collected negative");
        }

        Payment adj = new Payment();
        adj.setFeeAssignment(assignment);
        adj.setStudent(assignment.getStudent());
        adj.setAmountMinorUnits(request.amountMinorUnits());      // strictly positive; sign via direction
        adj.setCurrency(assignment.getCurrency());
        adj.setPaymentType(PaymentType.ADJUSTMENT);
        adj.setDirection(request.direction());                    // explicit; not ambiguous
        adj.setPaidOn(request.paidOn());
        adj.setMethod(PaymentMethod.OTHER);
        adj.setIdempotencyKey(request.idempotencyKey());
        adj.setRecordedBy(currentUser(caller));
        adj.setReversesPayment(request.reversesPaymentId() != null
                ? paymentRepository.findById(request.reversesPaymentId()).orElse(null) : null);
        adj.setReason(request.reason());
        adj = paymentRepository.saveAndFlush(adj);

        recomputeStatus(assignment, today);
        return toResponse(adj);
    }

    // ---------- reads ----------

    @Transactional(readOnly = true)
    public PaymentResponse findById(Long id) {
        return toResponse(paymentRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment with id " + id + " was not found")));
    }

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<PaymentResponse> byAssignment(Long assignmentId, org.springframework.data.domain.Pageable pageable) {
        return paymentRepository.findByFeeAssignment_Id(assignmentId, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<PaymentResponse> byStudent(Long studentId, org.springframework.data.domain.Pageable pageable) {
        return paymentRepository.findByStudent_Id(studentId, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> history(Long assignmentId) {
        return paymentRepository.findHistoryByAssignment(assignmentId).stream().map(this::toResponse).toList();
    }

    // ---------- helpers ----------

    private FeeAssignment lockAssignment(Long id) {
        return feeAssignmentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fee assignment with id " + id + " was not found"));
    }

    private void ensurePayable(FeeAssignment a) {
        if (a.getStatus() == FeeAssignmentStatus.CANCELLED) throw new IllegalArgumentException("Assignment is cancelled");
        if (a.getStatus() == FeeAssignmentStatus.WAIVED) throw new IllegalArgumentException("Assignment is waived; no balance");
    }

    private void recomputeStatus(FeeAssignment assignment, LocalDate today) {
        List<Payment> history = paymentRepository.findHistoryByAssignmentForUpdate(assignment.getId());
        FeeCalculation.FeeBalance bal = FeeCalculation.compute(assignment, history, today);
        // don't override admin-set CANCELLED/WAIVED
        if (assignment.getStatus() != FeeAssignmentStatus.CANCELLED && assignment.getStatus() != FeeAssignmentStatus.WAIVED) {
            assignment.setStatus(bal.status());
        }
        // @Version optimistic locking on FeeAssignment: concurrent writer -> OptimisticLock -> 409 + rollback.
        feeAssignmentRepository.save(assignment);
    }

    private void requireNonFuture(LocalDate date) {
        if (date == null) throw new IllegalArgumentException("Date is required");
        if (date.isAfter(LocalDate.now())) throw new IllegalArgumentException("Date cannot be in the future");
    }

    private User currentUser(UserPrincipal caller) {
        if (caller == null || caller.getId() == null) return null;
        return userRepository.findById(caller.getId()).orElse(null);
    }

    private PaymentResponse toResponse(Payment p) {
        return new PaymentResponse(
                p.getId(),
                p.getFeeAssignment() != null ? p.getFeeAssignment().getId() : null,
                p.getStudent() != null ? p.getStudent().getId() : null,
                p.getAmountMinorUnits(), p.getCurrency(), p.getPaymentType(), p.getDirection(),
                p.getPaidOn(), p.getMethod(), p.getExternalReference(), p.getIdempotencyKey(),
                p.getRecordedBy() != null ? p.getRecordedBy().getId() : null,
                p.getRecordedBy() != null ? p.getRecordedBy().getUsername() : null,
                p.getReversesPayment() != null ? p.getReversesPayment().getId() : null,
                p.getReason(), p.getCreatedAt(), p.getVersion());
    }
}
