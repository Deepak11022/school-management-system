package com.school.management.repository;

import com.school.management.entity.FeeAssignment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FeeAssignmentRepository extends JpaRepository<FeeAssignment, Long> {

    /** Duplicate-assignment prevention. */
    boolean existsByStudent_IdAndFeeStructure_IdAndPeriod(Long studentId, Long feeStructureId, String period);

    boolean existsByStudent_IdAndFeeStructure_IdAndPeriodAndIdNot(Long studentId, Long feeStructureId, String period, Long id);

    @EntityGraph(attributePaths = {"student", "feeStructure", "assignedBy"})
    Optional<FeeAssignment> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"student", "feeStructure", "assignedBy"})
    Page<FeeAssignment> findByStudent_Id(Long studentId, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "feeStructure", "assignedBy"})
    List<FeeAssignment> findByStudent_IdOrderByDueDateAsc(Long studentId);

    @EntityGraph(attributePaths = {"student", "feeStructure"})
    List<FeeAssignment> findByStudent_Section_IdOrderByStudent_IdAsc(Long sectionId);

    /**
     * Concurrency: explicit MySQL locking read. The plain JPA @Lock translation
     * was not observable as FOR UPDATE; this native query guarantees a locking
     * read that serializes payments for the same fee assignment.
     */
    @Query(value = "SELECT * FROM fee_assignments WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<FeeAssignment> findByIdForUpdate(@Param("id") Long id);

    /** Class-wise collection + overdue reporting. */
    @EntityGraph(attributePaths = {"student", "feeStructure"})
    List<FeeAssignment> findByStudent_Section_SchoolClass_Id(Long classId);

    @EntityGraph(attributePaths = {"student", "feeStructure"})
    List<FeeAssignment> findByDueDateBefore(LocalDate date);

    /** Number of payment-history rows for assignment (cannot delete assignment with payments). */
    @Query("SELECT COUNT(a) FROM FeeAssignment a WHERE a.id = :id")
    long countById(@Param("id") Long id);
}
