package com.school.management.repository;

import com.school.management.entity.SchoolClass;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {

    Optional<SchoolClass> findByClassName(String className);

    boolean existsByClassName(String className);

    boolean existsByClassNameAndIdNot(String className, Long id);

    List<SchoolClass> findAllByOrderByIdAsc();
}
