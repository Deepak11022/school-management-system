package com.school.management.controller;

import com.school.management.dto.ReportCardResponse;
import com.school.management.dto.ResultResponse;
import com.school.management.security.UserPrincipal;
import com.school.management.service.ResultService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/results")
public class ResultController {

    private final ResultService resultService;

    public ResultController(ResultService resultService) { this.resultService = resultService; }

    @GetMapping("/student/{studentId}")
    @PreAuthorize("hasRole('ADMIN') or @examAccessService.canReadStudentResultById(authentication.principal, #studentId)")
    public List<ResultResponse> forStudent(@PathVariable Long studentId, @AuthenticationPrincipal UserPrincipal principal) {
        return resultService.forStudent(studentId, principal);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public List<ResultResponse> mine(@AuthenticationPrincipal UserPrincipal principal) { return resultService.mine(principal); }

    @GetMapping("/exam/{examId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public List<ResultResponse> byExam(@PathVariable Long examId) { return resultService.byExam(examId); }

    @GetMapping("/report-card/{studentId}")
    @PreAuthorize("hasRole('ADMIN') or @examAccessService.canReadStudentResultById(authentication.principal, #studentId)")
    public ReportCardResponse reportCard(@PathVariable Long studentId,
                                         @RequestParam(required = false) Long academicYearId,
                                         @AuthenticationPrincipal UserPrincipal principal) {
        return resultService.reportCard(studentId, academicYearId, principal);
    }
}
