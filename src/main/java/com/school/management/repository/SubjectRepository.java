package com.school.management.repository;

import com.school.management.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    Optional<Subject> findBySubjectCode(String subjectCode);

    boolean existsBySubjectName(String subjectName);

    boolean existsBySubjectCode(String subjectCode);

    boolean existsBySubjectNameAndIdNot(String subjectName, Long id);

    boolean existsBySubjectCodeAndIdNot(String subjectCode, Long id);

    List<Subject> findAllByOrderBySubjectNameAsc();
}
