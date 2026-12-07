package com.school.management.controller;

import com.school.management.dto.FeeAssignmentRequest;
import com.school.management.dto.FeeAssignmentResponse;
import com.school.management.entity.FeeAssignmentStatus;
import com.school.management.security.UserPrincipal;
import com.school.management.service.FeeAssignmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Assign fees to students. ADMIN manage; assigned data read by admin/owner. */
@RestController
@RequestMapping("/api/fee-assignments")
public class FeeAssignmentController {

    private final FeeAssignmentService feeAssignmentService;

    public FeeAssignmentController(FeeAssignmentService feeAssignmentService) {
        this.feeAssignmentService = feeAssignmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public FeeAssignmentResponse create(@Valid @RequestBody FeeAssignmentRequest request,
                                        @AuthenticationPrincipal UserPrincipal principal) {
        return feeAssignmentService.create(request, principal);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @feeAccessService.isAssignmentOwner(authentication.principal, #id)")
    public FeeAssignmentResponse getById(@PathVariable Long id) {
        return feeAssignmentService.findById(id);
    }

    @GetMapping("/student/{studentId}")
    @PreAuthorize("hasRole('ADMIN') or @feeAccessService.isStudentSelfOrAdmin(authentication.principal, #studentId)")
    public List<FeeAssignmentResponse> byStudent(@PathVariable Long studentId) {
        return feeAssignmentService.byStudent(studentId);
    }

    @org.springframework.web.bind.annotation.PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public FeeAssignmentResponse setStatus(@PathVariable Long id, @RequestParam FeeAssignmentStatus status) {
        return feeAssignmentService.setStatus(id, status);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        feeAssignmentService.delete(id);
    }
}
