package com.school.management.repository;

import com.school.management.entity.FeeStructure;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FeeStructureRepository extends JpaRepository<FeeStructure, Long> {

    @EntityGraph(attributePaths = {"schoolClass", "section"})
    Optional<FeeStructure> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"schoolClass", "section"})
    Page<FeeStructure> findByActive(Boolean active, Pageable pageable);

    @EntityGraph(attributePaths = {"schoolClass", "section"})
    List<FeeStructure> findBySchoolClass_IdAndActive(Long classId, Boolean active);

    @EntityGraph(attributePaths = {"schoolClass", "section"})
    List<FeeStructure> findBySection_IdAndActive(Long sectionId, Boolean active);

    @EntityGraph(attributePaths = {"schoolClass", "section"})
    Page<FeeStructure> findByFeeType(com.school.management.entity.FeeType feeType, Pageable pageable);
}
