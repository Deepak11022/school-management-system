package com.school.management.controller;

import com.school.management.dto.ExamParticipationResponse;
import com.school.management.dto.ExamSubjectRequest;
import com.school.management.dto.ExamSubjectResponse;
import com.school.management.dto.ExaminationRequest;
import com.school.management.dto.ExaminationResponse;
import com.school.management.entity.ExamStatus;
import com.school.management.security.UserPrincipal;
import com.school.management.service.ExaminationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/exams")
public class ExaminationController {

    private final ExaminationService examinationService;

    public ExaminationController(ExaminationService examinationService) { this.examinationService = examinationService; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ExaminationResponse create(@Valid @RequestBody ExaminationRequest request,
                                      @AuthenticationPrincipal UserPrincipal principal) {
        return examinationService.create(request, principal);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public Page<ExaminationResponse> list(@RequestParam(required = false) ExamStatus status,
                                          @PageableDefault(size = 20) Pageable pageable) {
        return examinationService.findAll(status, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ExaminationResponse getById(@PathVariable Long id) { return examinationService.findById(id); }

    @GetMapping("/year/{academicYearId}")
    @PreAuthorize("isAuthenticated()")
    public List<ExaminationResponse> byYear(@PathVariable Long academicYearId) { return examinationService.byYear(academicYearId); }

    @GetMapping("/class/{classId}/year/{academicYearId}")
    @PreAuthorize("isAuthenticated()")
    public List<ExaminationResponse> byClassAndYear(@PathVariable Long classId, @PathVariable Long academicYearId) {
        return examinationService.byClassAndYear(classId, academicYearId);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ExaminationResponse update(@PathVariable Long id, @Valid @RequestBody ExaminationRequest request) {
        return examinationService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) { examinationService.delete(id); }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public ExaminationResponse publish(@PathVariable Long id) { return examinationService.publish(id); }

    // ---- subjects / scheduling ----
    @PostMapping("/{id}/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ExamSubjectResponse addSubject(@PathVariable Long id, @Valid @RequestBody ExamSubjectRequest request) {
        return examinationService.addSubject(id, request);
    }

    @GetMapping("/{id}/subjects")
    @PreAuthorize("isAuthenticated()")
    public List<ExamSubjectResponse> subjects(@PathVariable Long id) { return examinationService.subjects(id); }

    @PutMapping("/{id}/subjects/{subjectId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ExamSubjectResponse updateSubject(@PathVariable Long id, @PathVariable Long subjectId,
                                             @Valid @RequestBody ExamSubjectRequest request) {
        return examinationService.updateSubject(id, subjectId, request);
    }

    @DeleteMapping("/{id}/subjects/{subjectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void removeSubject(@PathVariable Long id, @PathVariable Long subjectId) { examinationService.removeSubject(id, subjectId); }

    // ---- roster ----
    @PostMapping("/{id}/roster")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ExamParticipationResponse> generateRoster(@PathVariable Long id) { return examinationService.generateRoster(id); }

    @GetMapping("/{id}/roster")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ExamParticipationResponse> roster(@PathVariable Long id) { return examinationService.roster(id); }
}
