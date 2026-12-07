package com.school.management.repository;

import com.school.management.entity.Attendance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    /** Duplicate prevention (app check; DB UNIQUE(student_id, attendance_date) backstop). */
    boolean existsByStudent_IdAndAttendanceDate(Long studentId, LocalDate attendanceDate);

    boolean existsByStudent_IdAndAttendanceDateAndIdNot(Long studentId, LocalDate attendanceDate, Long id);

    @EntityGraph(attributePaths = {"student", "section", "subject", "markedBy"})
    Optional<Attendance> findWithDetailsById(Long id);

    // ---- student ----
    @EntityGraph(attributePaths = {"student", "section", "subject", "markedBy"})
    Page<Attendance> findByStudent_Id(Long studentId, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "section", "subject", "markedBy"})
    List<Attendance> findByStudent_IdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
            Long studentId, LocalDate from, LocalDate to);

    // ---- section ----
    @EntityGraph(attributePaths = {"student", "section", "subject", "markedBy"})
    Page<Attendance> findBySection_Id(Long sectionId, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "section", "subject", "markedBy"})
    List<Attendance> findBySection_IdAndAttendanceDateOrderByStudent_FirstNameAscStudent_LastNameAsc(
            Long sectionId, LocalDate attendanceDate);

    @EntityGraph(attributePaths = {"student", "section", "subject", "markedBy"})
    Page<Attendance> findBySection_IdAndAttendanceDate(Long sectionId, LocalDate attendanceDate, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "section", "subject", "markedBy"})
    Page<Attendance> findBySection_IdAndAttendanceDateBetween(Long sectionId, LocalDate from, LocalDate to, Pageable pageable);

    // ---- filters (single query used by service for ad-hoc listing) ----
    @EntityGraph(attributePaths = {"student", "section", "subject", "markedBy"})
    @Query("""
            SELECT a FROM Attendance a
            WHERE (:sectionId IS NULL OR a.section.id = :sectionId)
              AND (:studentId IS NULL OR a.student.id = :studentId)
              AND (:subjectId IS NULL OR a.subject.id = :subjectId)
              AND (:status IS NULL OR a.status = :status)
              AND (:from IS NULL OR a.attendanceDate >= :from)
              AND (:to IS NULL OR a.attendanceDate <= :to)
            ORDER BY a.attendanceDate DESC, a.id ASC
            """)
    Page<Attendance> search(@Param("sectionId") Long sectionId,
                            @Param("studentId") Long studentId,
                            @Param("subjectId") Long subjectId,
                            @Param("status") com.school.management.entity.AttendanceStatus status,
                            @Param("from") LocalDate from,
                            @Param("to") LocalDate to,
                            Pageable pageable);

    // ---- per-student status counts (percentage policy computed in service) ----
    @Query("""
            SELECT a.status AS status, COUNT(a) AS cnt FROM Attendance a
            WHERE a.student.id = :studentId
              AND a.attendanceDate >= :from AND a.attendanceDate <= :to
            GROUP BY a.status
            """)
    List<Object[]> countByStudentAndStatus(@Param("studentId") Long studentId,
                                           @Param("from") LocalDate from,
                                           @Param("to") LocalDate to);

    @Query("""
            SELECT a.status AS status, COUNT(a) AS cnt FROM Attendance a
            WHERE a.section.id = :sectionId
              AND a.attendanceDate >= :from AND a.attendanceDate <= :to
            GROUP BY a.status
            """)
    List<Object[]> countBySectionAndStatus(@Param("sectionId") Long sectionId,
                                           @Param("from") LocalDate from,
                                           @Param("to") LocalDate to);

    /** Section-wise percentage per student is computed in service; raw counts here. */
    @Query("""
            SELECT a.student.id AS studentId, a.status AS status, COUNT(a) AS cnt FROM Attendance a
            WHERE a.section.id = :sectionId
              AND a.attendanceDate >= :from AND a.attendanceDate <= :to
            GROUP BY a.student.id, a.status
            """)
    List<Object[]> countBySectionStudentStatus(@Param("sectionId") Long sectionId,
                                               @Param("from") LocalDate from,
                                               @Param("to") LocalDate to);

    long countByAttendanceDate(LocalDate attendanceDate);

    long countByAttendanceDateAndStatus(LocalDate attendanceDate, com.school.management.entity.AttendanceStatus status);
}

