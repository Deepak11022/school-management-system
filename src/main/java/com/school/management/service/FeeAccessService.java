package com.school.management.service;

import com.school.management.entity.Student;
import com.school.management.repository.FeeAssignmentRepository;
import com.school.management.repository.PaymentRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.security.UserPrincipal;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * Fee authorization / IDOR prevention. PARENT NOT implemented (no secure
 * parent-student relationship). TEACHER has NO financial access.
 */
@Service
public class FeeAccessService {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_STUDENT = "STUDENT";

    private final FeeAssignmentRepository feeAssignmentRepository;
    private final StudentRepository studentRepository;
    private final PaymentRepository paymentRepository;

    public FeeAccessService(FeeAssignmentRepository feeAssignmentRepository, StudentRepository studentRepository,
                            PaymentRepository paymentRepository) {
        this.feeAssignmentRepository = feeAssignmentRepository;
        this.studentRepository = studentRepository;
        this.paymentRepository = paymentRepository;
    }

    public boolean isAdmin(UserPrincipal p) { return p != null && ROLE_ADMIN.equals(p.getRoleName()); }

    public boolean isStudent(UserPrincipal p) { return p != null && ROLE_STUDENT.equals(p.getRoleName()); }

    public boolean isStudentSelfOrAdmin(UserPrincipal p, Long studentId) {
        if (p == null) return false;
        if (isAdmin(p)) return true;
        if (!isStudent(p)) return false;
        return studentRepository.findById(studentId)
                .map(s -> s.getUser() != null && Objects.equals(s.getUser().getId(), p.getId()))
                .orElse(false);
    }

    /** Student id whose data the caller owns (for own-only student reads). */
    public boolean ownsStudent(UserPrincipal p, Student s) {
        return p != null && s != null && s.getUser() != null && Objects.equals(s.getUser().getId(), p.getId());
    }

    public boolean isAssignmentOwner(UserPrincipal p, Long assignmentId) {
        if (p == null) return false;
        if (isAdmin(p)) return true;
        if (!isStudent(p)) return false;
        return feeAssignmentRepository.findById(assignmentId)
                .map(a -> ownsStudent(p, a.getStudent()))
                .orElse(false);
    }

    /** Owner of a PAYMENT (via its fee assignment's student). Fixes payment-id vs assignment-id confusion. */
    public boolean isPaymentOwner(UserPrincipal p, Long paymentId) {
        if (p == null) return false;
        if (isAdmin(p)) return true;
        if (!isStudent(p)) return false;
        return paymentRepository.findById(paymentId)
                .map(pay -> pay.getFeeAssignment() != null && ownsStudent(p, pay.getFeeAssignment().getStudent()))
                .orElse(false);
    }
}
