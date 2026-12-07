package com.school.management.controller;

import com.school.management.dto.BulkMarksRequest;
import com.school.management.dto.MarkEntryRequest;
import com.school.management.dto.StudentMarkResponse;
import com.school.management.security.UserPrincipal;
import com.school.management.service.MarksService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/marks")
public class MarksController {

    private final MarksService marksService;

    public MarksController(MarksService marksService) { this.marksService = marksService; }

    @PostMapping("/bulk")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public List<StudentMarkResponse> bulk(@Valid @RequestBody BulkMarksRequest request,
                                          @AuthenticationPrincipal UserPrincipal principal) {
        return marksService.bulkMarks(request, principal);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public StudentMarkResponse update(@PathVariable Long id, @Valid @RequestBody MarkEntryRequest request,
                                      @AuthenticationPrincipal UserPrincipal principal) {
        return marksService.updateMark(id, request, principal);
    }

    @GetMapping("/exam-subject/{examSubjectId}")
    @PreAuthorize("isAuthenticated()")
    public List<StudentMarkResponse> byExamSubject(@PathVariable Long examSubjectId) { return marksService.byExamSubject(examSubjectId); }

    @GetMapping("/student/{studentId}")
    @PreAuthorize("hasRole('ADMIN') or @examAccessService.canReadStudentResultById(authentication.principal, #studentId)")
    public Page<StudentMarkResponse> byStudent(@PathVariable Long studentId,
                                               @PageableDefault(size = 20) Pageable pageable,
                                               @AuthenticationPrincipal UserPrincipal principal) {
        return marksService.byStudent(studentId, principal, pageable);
    }
}
