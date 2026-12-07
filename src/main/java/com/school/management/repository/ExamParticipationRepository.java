package com.school.management.repository;

import com.school.management.entity.ExamParticipation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamParticipationRepository extends JpaRepository<ExamParticipation, Long> {

    boolean existsByExamSubject_IdAndStudent_Id(Long examSubjectId, Long studentId);

    java.util.Optional<ExamParticipation> findByExamSubject_IdAndStudent_Id(Long examSubjectId, Long studentId);

    @EntityGraph(attributePaths = {"examSubject", "student"})
    Optional<ExamParticipation> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"student"})
    List<ExamParticipation> findByExamSubject_Id(Long examSubjectId);

    @EntityGraph(attributePaths = {"examSubject", "examSubject.subject"})
    List<ExamParticipation> findByStudent_Id(Long studentId);
}
