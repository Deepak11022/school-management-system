package com.school.management.repository;

import com.school.management.entity.StudentMark;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentMarkRepository extends JpaRepository<StudentMark, Long> {

    boolean existsByExamSubject_IdAndStudent_Id(Long examSubjectId, Long studentId);

    java.util.Optional<StudentMark> findByExamSubject_IdAndStudent_Id(Long examSubjectId, Long studentId);

    @EntityGraph(attributePaths = {"examSubject", "student", "enteredBy"})
    Optional<StudentMark> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"examSubject", "student"})
    List<StudentMark> findByExamSubject_Id(Long examSubjectId);

    @EntityGraph(attributePaths = {"examSubject", "examSubject.subject", "examSubject.examination"})
    Page<StudentMark> findByStudent_Id(Long studentId, Pageable pageable);

    @EntityGraph(attributePaths = {"examSubject", "examSubject.subject", "student"})
    List<StudentMark> findByExamSubject_Examination_Id(Long examinationId);
}
