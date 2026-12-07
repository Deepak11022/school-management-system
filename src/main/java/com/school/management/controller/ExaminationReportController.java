package com.school.management.controller;

import com.school.management.dto.ExaminationSummaryResponse;
import com.school.management.dto.GradeRuleRequest;
import com.school.management.dto.GradeRuleResponse;
import com.school.management.service.ExaminationService;
import com.school.management.service.GradeService;
import com.school.management.service.ResultService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/examination-reports")
public class ExaminationReportController {

    private final ResultService resultService;
    private final GradeService gradeService;
    private final ExaminationService examinationService;

    public ExaminationReportController(ResultService resultService, GradeService gradeService, ExaminationService examinationService) {
        this.resultService = resultService;
        this.gradeService = gradeService;
        this.examinationService = examinationService;
    }

    @GetMapping("/exam/{examId}/summary")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public ExaminationSummaryResponse examSummary(@PathVariable Long examId) { return resultService.summary(examId); }

    @GetMapping("/class/{classId}/summary")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ExaminationSummaryResponse> classSummary(@PathVariable Long classId,
                                                         @RequestParam Long academicYearId) {
        return examinationService.byClassAndYear(classId, academicYearId).stream()
                .map(e -> resultService.summary(e.id())).toList();
    }

    @GetMapping("/grade-rules")
    @PreAuthorize("hasRole('ADMIN')")
    public List<GradeRuleResponse> gradeRules(@RequestParam(required = false) Long academicYearId) {
        return gradeService.findAll(academicYearId);
    }

    @PostMapping("/grade-rules")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public GradeRuleResponse createGradeRule(@Valid @RequestBody GradeRuleRequest request) {
        return gradeService.create(request);
    }
}
