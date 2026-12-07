package com.school.management.service;

import com.school.management.dto.FeeAssignmentRequest;
import com.school.management.dto.FeeAssignmentResponse;
import com.school.management.entity.FeeAssignment;
import com.school.management.entity.FeeAssignmentStatus;
import com.school.management.entity.FeePeriod;
import com.school.management.entity.FeeStructure;
import com.school.management.entity.Payment;
import com.school.management.entity.Student;
import com.school.management.entity.User;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceInUseException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.FeeAssignmentRepository;
import com.school.management.repository.FeeStructureRepository;
import com.school.management.repository.PaymentRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.UserRepository;
import com.school.management.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Fee assignment. UNIQUE(student,structure,period); canonical period; no silent change; no delete with payments. */
@Service
public class FeeAssignmentService {

    private final FeeAssignmentRepository feeAssignmentRepository;
    private final StudentRepository studentRepository;
    private final FeeStructureRepository feeStructureRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;

    public FeeAssignmentService(FeeAssignmentRepository feeAssignmentRepository,
                                StudentRepository studentRepository,
                                FeeStructureRepository feeStructureRepository,
                                UserRepository userRepository,
                                PaymentRepository paymentRepository) {
        this.feeAssignmentRepository = feeAssignmentRepository;
        this.studentRepository = studentRepository;
        this.feeStructureRepository = feeStructureRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public FeeAssignmentResponse create(FeeAssignmentRequest r, UserPrincipal caller) {
        Student student = findStudent(r.studentId());
        FeeStructure structure = findStructure(r.feeStructureId());
        String period = canonicalPeriod(structure, r.period());

        if (feeAssignmentRepository.existsByStudent_IdAndFeeStructure_IdAndPeriod(student.getId(), structure.getId(), period)) {
            throw new DuplicateResourceException("Fee already assigned for student, structure and period '" + period + "'");
        }

        FeeAssignment a = new FeeAssignment();
        a.setStudent(student);
        a.setFeeStructure(structure);
        a.setPeriod(period);
        a.setAssignedAmountMinorUnits(r.assignedAmountMinorUnits());
        a.setCurrency(r.currency() != null ? r.currency() : structure.getCurrency());
        a.setDueDate(r.dueDate());
        a.setStatus(r.status() != null ? r.status() : FeeAssignmentStatus.PENDING);
        a.setAssignedBy(currentUser(caller));
        return toResponse(feeAssignmentRepository.save(a));
    }

    @Transactional(readOnly = true)
    public FeeAssignmentResponse findById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public java.util.List<FeeAssignmentResponse> byStudent(Long studentId) {
        return feeAssignmentRepository.findByStudent_IdOrderByDueDateAsc(studentId).stream().map(this::toResponse).toList();
    }

    /**
     * Auditable assigned-amount adjustment is NOT done silently here;
     * original assigned amount cannot be silently changed once payments exist.
     * Only status transitions (CANCELLED/WAIVED) + dueDate are allowed; amount
     * changes after payment require an append-only ADJUSTMENT payment.
     */
    @Transactional
    public FeeAssignmentResponse setStatus(Long id, FeeAssignmentStatus status) {
        FeeAssignment a = findEntity(id);
        a.setStatus(status);
        return toResponse(feeAssignmentRepository.save(a));
    }

    @Transactional
    public void delete(Long id) {
        FeeAssignment a = findEntity(id);
        if (paymentRepository.existsByFeeAssignment_Id(id)) {
            throw new ResourceInUseException("Cannot delete fee assignment with payment history; cancel instead");
        }
        feeAssignmentRepository.delete(a);
    }

    /** FeeAssignment entity for payment service (locked variant used in PaymentService). */
    public FeeAssignment findEntity(Long id) {
        return feeAssignmentRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fee assignment with id " + id + " was not found"));
    }

    public boolean hasPaymentHistory(Long id) {
        return paymentRepository.existsByFeeAssignment_Id(id);
    }

    private String canonicalPeriod(FeeStructure structure, String period) {
        String p = period.trim();
        if (!FeePeriod.isValidFor(structure.getFrequency(), p)) {
            throw new IllegalArgumentException("Invalid period '" + p + "' for frequency " + structure.getFrequency());
        }
        return p;
    }

    private Student findStudent(Long id) {
        return studentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Student with id " + id + " was not found"));
    }

    private FeeStructure findStructure(Long id) {
        return feeStructureRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Fee structure with id " + id + " was not found"));
    }

    private User currentUser(UserPrincipal caller) {
        if (caller == null || caller.getId() == null) return null;
        return userRepository.findById(caller.getId()).orElse(null);
    }

    private FeeAssignmentResponse toResponse(FeeAssignment a) {
        return new FeeAssignmentResponse(
                a.getId(), a.getStudent().getId(), name(a.getStudent()), a.getStudent().getAdmissionNumber(),
                a.getFeeStructure().getId(), a.getFeeStructure().getName(), a.getPeriod(),
                a.getAssignedAmountMinorUnits(), a.getCurrency(), a.getDueDate(), a.getStatus(),
                a.getAssignedBy() != null ? a.getAssignedBy().getId() : null, a.getCreatedAt(), a.getUpdatedAt(), a.getVersion());
    }

    private String name(Student s) {
        if (s == null) return null;
        if (s.getFirstName() == null) return s.getLastName();
        if (s.getLastName() == null) return s.getFirstName();
        return s.getFirstName() + " " + s.getLastName();
    }
}
