package com.school.management.service;

import com.school.management.dto.ReceiptResponse;
import com.school.management.entity.Payment;
import com.school.management.entity.PaymentReceipt;
import com.school.management.entity.User;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.PaymentReceiptRepository;
import com.school.management.repository.UserRepository;
import com.school.management.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Receipt issuance. Unique number; one per payment; rollback-safe; no multiple receipts unless reissue policy. */
@Service
public class ReceiptService {

    private final PaymentReceiptRepository paymentReceiptRepository;
    private final UserRepository userRepository;

    public ReceiptService(PaymentReceiptRepository paymentReceiptRepository, UserRepository userRepository) {
        this.paymentReceiptRepository = paymentReceiptRepository;
        this.userRepository = userRepository;
    }

    /** Called inside payment transaction; throws -> rollback payment too. */
    @Transactional
    public PaymentReceipt issue(Payment payment, UserPrincipal caller) {
        if (paymentReceiptRepository.existsByPayment_Id(payment.getId())) {
            throw new DuplicateResourceException("Receipt already issued for payment " + payment.getId());
        }
        PaymentReceipt r = new PaymentReceipt();
        r.setPayment(payment);
        r.setReceiptNumber(generateReceiptNumber());
        r.setIssuedBy(currentUser(caller));
        r.setSnapshot(snapshot(payment));
        return paymentReceiptRepository.save(r); // DB UNIQUE receipt_number + UNIQUE payment backstop
    }

    @Transactional(readOnly = true)
    public ReceiptResponse findByPayment(Long paymentId) {
        return toResponse(paymentReceiptRepository.findByPayment_Id(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Receipt for payment " + paymentId + " was not found")));
    }

    @Transactional(readOnly = true)
    public ReceiptResponse findByNumber(String receiptNumber) {
        return toResponse(paymentReceiptRepository.findByReceiptNumber(receiptNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Receipt '" + receiptNumber + "' was not found")));
    }

    /** Concurrency-safe unique number; DB UNIQUE backstop. */
    private String generateReceiptNumber() {
        return "RCP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }

    private String snapshot(Payment p) {
        return "paymentId=" + p.getId()
                + ";studentId=" + (p.getStudent() != null ? p.getStudent().getId() : null)
                + ";feeAssignmentId=" + (p.getFeeAssignment() != null ? p.getFeeAssignment().getId() : null)
                + ";amountMinorUnits=" + p.getAmountMinorUnits()
                + ";currency=" + p.getCurrency()
                + ";type=" + p.getPaymentType()
                + ";direction=" + p.getDirection()
                + ";paidOn=" + p.getPaidOn()
                + ";method=" + p.getMethod();
    }

    private User currentUser(UserPrincipal caller) {
        if (caller == null || caller.getId() == null) return null;
        return userRepository.findById(caller.getId()).orElse(null);
    }

    private ReceiptResponse toResponse(PaymentReceipt r) {
        return new ReceiptResponse(r.getId(), r.getPayment().getId(), r.getReceiptNumber(), r.getIssuedAt(),
                r.getIssuedBy() != null ? r.getIssuedBy().getId() : null, r.getPdfPath(), r.getSnapshot());
    }
}
