package com.school.management.repository;

import com.school.management.entity.Section;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SectionRepository extends JpaRepository<Section, Long> {

    @EntityGraph(attributePaths = "schoolClass")
    List<Section> findAllByOrderBySchoolClass_IdAscSectionNameAsc();

    @EntityGraph(attributePaths = "schoolClass")
    List<Section> findBySchoolClass_IdOrderBySectionNameAsc(Long classId);

    Optional<Section> findBySchoolClass_IdAndSectionName(Long classId, String sectionName);

    boolean existsBySchoolClass_IdAndSectionName(Long classId, String sectionName);

    boolean existsBySchoolClass_IdAndSectionNameAndIdNot(Long classId, String sectionName, Long id);

    boolean existsBySchoolClass_Id(Long classId);
}
