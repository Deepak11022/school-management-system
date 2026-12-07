package com.school.management.repository;

import com.school.management.entity.ExamSubject;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface ExamSubjectRepository extends JpaRepository<ExamSubject, Long> {

    boolean existsByExamination_IdAndSubject_Id(Long examinationId, Long subjectId);

    @EntityGraph(attributePaths = {"examination", "subject"})
    Optional<ExamSubject> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"examination", "subject"})
    List<ExamSubject> findByExamination_Id(Long examinationId);

    /** Overlap detection: same day and intersecting time range. Caller extends to section scope. */
    @Query("""
            SELECT e FROM ExamSubject e
            JOIN e.examination ex
            WHERE e.examDate = :date
              AND e.startTime < :end
              AND e.endTime > :start
              AND (:examinationId IS NULL OR ex.id <> :examinationId)
            """)
    List<ExamSubject> findOverlapping(@Param("date") LocalDate date,
                                      @Param("start") LocalTime start,
                                      @Param("end") LocalTime end,
                                      @Param("examinationId") Long examinationId);
}
