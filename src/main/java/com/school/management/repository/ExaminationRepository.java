package com.school.management.repository;

import com.school.management.entity.ExamStatus;
import com.school.management.entity.Examination;
import com.school.management.entity.ExamType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExaminationRepository extends JpaRepository<Examination, Long> {

    boolean existsByCode(String code);
    boolean existsByCodeAndIdNot(String code, Long id);

    @EntityGraph(attributePaths = {"academicYear", "schoolClass", "section", "createdBy"})
    Optional<Examination> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"academicYear", "schoolClass", "section"})
    List<Examination> findByAcademicYear_Id(Long academicYearId);

    @EntityGraph(attributePaths = {"academicYear", "schoolClass", "section"})
    List<Examination> findBySchoolClass_IdAndAcademicYear_Id(Long classId, Long academicYearId);

    @EntityGraph(attributePaths = {"academicYear", "schoolClass", "section"})
    Page<Examination> findByStatus(ExamStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"academicYear", "schoolClass", "section"})
    List<Examination> findByExamType(ExamType examType);
}
