package com.school.management.repository;

import com.school.management.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /** Idempotency / duplicate-payment prevention. */
    boolean existsByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    @EntityGraph(attributePaths = {"feeAssignment", "student", "recordedBy", "reversesPayment"})
    Optional<Payment> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"feeAssignment", "student", "recordedBy"})
    Page<Payment> findByFeeAssignment_Id(Long feeAssignmentId, Pageable pageable);

    @EntityGraph(attributePaths = {"feeAssignment", "student", "recordedBy"})
    Page<Payment> findByStudent_Id(Long studentId, Pageable pageable);

    @EntityGraph(attributePaths = {"feeAssignment", "student"})
    List<Payment> findByFeeAssignment_IdOrderByCreatedAtAsc(Long feeAssignmentId);

    @EntityGraph(attributePaths = {"feeAssignment", "student"})
    List<Payment> findByPaidOnBetweenOrderByPaidOnAsc(LocalDate from, LocalDate to);

    /**
     * Net collected for an assignment; direction handled in service, NOT a blind sum.
     * Ordinary read for ledger/report use (no row locks).
     */
    @Query("SELECT p FROM Payment p WHERE p.feeAssignment.id = :assignmentId ORDER BY p.createdAt ASC, p.id ASC")
    List<Payment> findHistoryByAssignment(@Param("assignmentId") Long assignmentId);

    /**
     * PAYMENT-WRITE ONLY: explicit MySQL FOR UPDATE current read + gap lock on
     * the assignment's payment range so no competing payment can be inserted
     * while the outstanding balance is computed. Do NOT use in read-only reports.
     */
    @Query(value = "SELECT * FROM payments WHERE fee_assignment_id = :assignmentId ORDER BY created_at ASC, id ASC FOR UPDATE",
            nativeQuery = true)
    List<Payment> findHistoryByAssignmentForUpdate(@Param("assignmentId") Long assignmentId);

    /** Whether assignment has any payment history (blocks silent delete). */
    boolean existsByFeeAssignment_Id(Long feeAssignmentId);

    /** Class-wise collection report. */
    @Query("SELECT p FROM Payment p JOIN p.student s JOIN s.section sec WHERE sec.schoolClass.id = :classId AND p.paidOn BETWEEN :from AND :to")
    List<Payment> findByClassAndDateRange(@Param("classId") Long classId, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
