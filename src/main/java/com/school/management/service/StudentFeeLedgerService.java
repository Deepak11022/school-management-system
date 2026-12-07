package com.school.management.service;

import com.school.management.dto.PaymentResponse;
import com.school.management.dto.StudentFeeLedgerResponse;
import com.school.management.entity.FeeAssignment;
import com.school.management.entity.FeeAssignmentStatus;
import com.school.management.entity.Payment;
import com.school.management.entity.Student;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.FeeAssignmentRepository;
import com.school.management.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** StudentFeeLedger DERIVED read model. Not stored. INR minor units. */
@Service
public class StudentFeeLedgerService {

    private final FeeAssignmentRepository feeAssignmentRepository;
    private final PaymentRepository paymentRepository;

    public StudentFeeLedgerService(FeeAssignmentRepository feeAssignmentRepository, PaymentRepository paymentRepository) {
        this.feeAssignmentRepository = feeAssignmentRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional(readOnly = true)
    public StudentFeeLedgerResponse ledger(Long assignmentId) {
        FeeAssignment a = feeAssignmentRepository.findWithDetailsById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Fee assignment with id " + assignmentId + " was not found"));
        List<Payment> history = paymentRepository.findHistoryByAssignment(assignmentId);
        return toLedger(a, history);
    }

    @Transactional(readOnly = true)
    public List<StudentFeeLedgerResponse> studentLedger(Long studentId) {
        LocalDate today = LocalDate.now();
        return feeAssignmentRepository.findByStudent_IdOrderByDueDateAsc(studentId).stream()
                .map(a -> toLedger(a, paymentRepository.findHistoryByAssignment(a.getId())))
                .toList();
    }

    private StudentFeeLedgerResponse toLedger(FeeAssignment a, List<Payment> history) {
        FeeCalculation.FeeBalance bal = FeeCalculation.compute(a, history, LocalDate.now());
        Student s = a.getStudent();
        List<PaymentResponse> tx = history.stream().map(this::toPayment).toList();
        return new StudentFeeLedgerResponse(
                a.getId(), s.getId(), name(s), s.getAdmissionNumber(),
                a.getFeeStructure().getId(), a.getFeeStructure().getName(), a.getPeriod(), a.getDueDate(),
                bal.assignedMinorUnits(), bal.collectedMinorUnits(), bal.balanceMinorUnits(),
                a.getCurrency(),
                bal.status() == FeeAssignmentStatus.OVERDUE ? FeeAssignmentStatus.OVERDUE : bal.status(),
                bal.overdue(), tx);
    }

    private String name(Student s) {
        if (s == null) return null;
        if (s.getFirstName() == null) return s.getLastName();
        if (s.getLastName() == null) return s.getFirstName();
        return s.getFirstName() + " " + s.getLastName();
    }

    private PaymentResponse toPayment(Payment p) {
        return new PaymentResponse(p.getId(),
                p.getFeeAssignment() != null ? p.getFeeAssignment().getId() : null,
                p.getStudent() != null ? p.getStudent().getId() : null,
                p.getAmountMinorUnits(), p.getCurrency(), p.getPaymentType(), p.getDirection(), p.getPaidOn(),
                p.getMethod(), p.getExternalReference(), p.getIdempotencyKey(),
                p.getRecordedBy() != null ? p.getRecordedBy().getId() : null,
                p.getRecordedBy() != null ? p.getRecordedBy().getUsername() : null,
                p.getReversesPayment() != null ? p.getReversesPayment().getId() : null,
                p.getReason(), p.getCreatedAt(), p.getVersion());
    }
}
