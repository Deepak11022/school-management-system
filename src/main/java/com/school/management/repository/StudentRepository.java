package com.school.management.repository;

import com.school.management.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByAdmissionNumber(String admissionNumber);

    boolean existsByAdmissionNumber(String admissionNumber);

    Optional<Student> findByUser_Id(Long userId);

    List<Student> findBySection_IdOrderByFirstNameAscLastNameAsc(Long sectionId);

    long countBySection_Id(Long sectionId);

    boolean existsBySection_Id(Long sectionId);

    List<Student> findBySection_SchoolClass_IdOrderByFirstNameAscLastNameAsc(Long classId);

    long countBySection_SchoolClass_Id(Long classId);
}
