package com.school.management.repository;

import com.school.management.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByAdmissionNumber(String admissionNumber);

    boolean existsByAdmissionNumber(String admissionNumber);

    boolean existsByAdmissionNumberAndIdNot(String admissionNumber, Long id);

    Optional<Student> findByRollNumber(String rollNumber);

    boolean existsByRollNumber(String rollNumber);

    boolean existsByRollNumberAndIdNot(String rollNumber, Long id);

    boolean existsByRollNumberAndAcademicYear_Id(String rollNumber, Long academicYearId);

    boolean existsByRollNumberAndAcademicYear_IdAndIdNot(String rollNumber, Long academicYearId, Long id);

    boolean existsByRollNumberAndAcademicYearIsNull(String rollNumber);

    boolean existsByRollNumberAndAcademicYearIsNullAndIdNot(String rollNumber, Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    Optional<Student> findByUser_Id(Long userId);

    List<Student> findBySection_IdOrderByFirstNameAscLastNameAsc(Long sectionId);

    long countBySection_Id(Long sectionId);

    boolean existsBySection_Id(Long sectionId);

    List<Student> findBySection_SchoolClass_IdOrderByFirstNameAscLastNameAsc(Long classId);

    long countBySection_SchoolClass_Id(Long classId);

    List<Student> findTop5ByOrderByCreatedAtDesc();

    List<Student> findByAcademicYear_IdOrderByFirstNameAscLastNameAsc(Long academicYearId);

    List<Student> findBySection_IdAndAcademicYear_IdOrderByFirstNameAscLastNameAsc(Long sectionId, Long academicYearId);
}
