package com.school.management.repository;

import com.school.management.entity.GradeRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GradeRuleRepository extends JpaRepository<GradeRule, Long> {

    List<GradeRule> findByAcademicYear_IdOrderByMinPercentageAsc(Long academicYearId);

    List<GradeRule> findByAcademicYearIsNullOrderByMinPercentageAsc();

    Optional<GradeRule> findFirstByAcademicYear_IdAndMinPercentageLessThanEqualAndMaxPercentageGreaterThanEqualOrderByMinPercentageDesc(
            Long academicYearId, java.math.BigDecimal percentage, java.math.BigDecimal percentage2);
}
