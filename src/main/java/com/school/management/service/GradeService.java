package com.school.management.service;

import com.school.management.dto.GradeRuleResponse;
import com.school.management.entity.GradeRule;
import com.school.management.repository.AcademicYearRepository;
import com.school.management.repository.GradeRuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Grade lookup + default scale when no GradeRule is configured. Used by MarksService/ResultService. */
@Service
public class GradeService {

    /** Fallback bands (approved default; configurable via grade_rules). */
    private static final GradeBand[] DEFAULTS = {
            new GradeBand("A+", 90, true), new GradeBand("A", 80, true),
            new GradeBand("B+", 70, true), new GradeBand("B", 60, true),
            new GradeBand("C", 50, true), new GradeBand("D", 40, true),
            new GradeBand("F", 0, false)
    };

    private final GradeRuleRepository gradeRuleRepository;
    private final AcademicYearRepository academicYearRepository;

    public GradeService(GradeRuleRepository gradeRuleRepository, AcademicYearRepository academicYearRepository) {
        this.gradeRuleRepository = gradeRuleRepository;
        this.academicYearRepository = academicYearRepository;
    }

    @Transactional(readOnly = true)
    public String gradeFor(Long academicYearId, BigDecimal percentage) {
        if (percentage == null) return null;
        List<GradeRule> rules = gradeRuleRepository
                .findFirstByAcademicYear_IdAndMinPercentageLessThanEqualAndMaxPercentageGreaterThanEqualOrderByMinPercentageDesc(
                        academicYearId, percentage, percentage)
                .map(List::of)
                .orElseGet(() -> gradeRuleRepository.findByAcademicYearIsNullOrderByMinPercentageAsc());
        for (GradeRule r : rules) {
            if (percentage.compareTo(r.getMinPercentage()) >= 0 && percentage.compareTo(r.getMaxPercentage()) <= 0) {
                return r.getGrade();
            }
        }
        for (GradeBand b : DEFAULTS) if (percentage.compareTo(BigDecimal.valueOf(b.min)) >= 0) return b.grade;
        return "F";
    }

    @Transactional(readOnly = true)
    public boolean isPassingGrade(Long academicYearId, String grade) {
        for (GradeRule r : gradeRuleRepository.findByAcademicYear_IdOrderByMinPercentageAsc(academicYearId)) {
            if (r.getGrade().equals(grade)) return Boolean.TRUE.equals(r.getIsPass());
        }
        for (GradeRule r : gradeRuleRepository.findByAcademicYearIsNullOrderByMinPercentageAsc()) {
            if (r.getGrade().equals(grade)) return Boolean.TRUE.equals(r.getIsPass());
        }
        for (GradeBand b : DEFAULTS) if (b.grade.equals(grade)) return b.pass;
        return false;
    }

    public BigDecimal percentage(BigDecimal obtained, BigDecimal maximum) {
        if (obtained == null || maximum == null || maximum.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return obtained.multiply(BigDecimal.valueOf(100)).divide(maximum, 2, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public List<GradeRuleResponse> findAll(Long academicYearId) {
        List<GradeRule> rules = academicYearId == null
                ? gradeRuleRepository.findByAcademicYearIsNullOrderByMinPercentageAsc()
                : gradeRuleRepository.findByAcademicYear_IdOrderByMinPercentageAsc(academicYearId);
        return rules.stream().map(r -> new GradeRuleResponse(r.getId(),
                r.getAcademicYear() != null ? r.getAcademicYear().getId() : null,
                r.getMinPercentage(), r.getMaxPercentage(), r.getGrade(), r.getGradePoint(),
                Boolean.TRUE.equals(r.getIsPass()), r.getVersion())).toList();
    }

    @Transactional
    public GradeRuleResponse create(com.school.management.dto.GradeRuleRequest r) {
        if (r.maxPercentage().compareTo(r.minPercentage()) < 0) throw new IllegalArgumentException("Invalid grade range");
        GradeRule g = new GradeRule();
        if (r.academicYearId() != null) {
            g.setAcademicYear(academicYearRepository.findById(r.academicYearId())
                    .orElseThrow(() -> new com.school.management.exception.ResourceNotFoundException(
                            "Academic year with id " + r.academicYearId() + " was not found")));
        }
        g.setMinPercentage(r.minPercentage());
        g.setMaxPercentage(r.maxPercentage());
        g.setGrade(r.grade().trim().toUpperCase());
        g.setGradePoint(r.gradePoint());
        g.setIsPass(r.isPass() == null || r.isPass());
        // academic year association handled in GradeRuleController -> service overload
        GradeRule saved = gradeRuleRepository.save(g);
        return new GradeRuleResponse(saved.getId(),
                saved.getAcademicYear() != null ? saved.getAcademicYear().getId() : null,
                saved.getMinPercentage(), saved.getMaxPercentage(),
                saved.getGrade(), saved.getGradePoint(), Boolean.TRUE.equals(saved.getIsPass()), saved.getVersion());
    }

    private record GradeBand(String grade, int min, boolean pass) {}
}
