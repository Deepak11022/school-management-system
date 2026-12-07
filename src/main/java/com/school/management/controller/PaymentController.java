package com.school.management.controller;

import com.school.management.dto.AdjustmentRequest;
import com.school.management.dto.PaymentRequest;
import com.school.management.dto.PaymentResponse;
import com.school.management.dto.RefundRequest;
import com.school.management.security.UserPrincipal;
import com.school.management.service.PaymentService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * APPEND-ONLY payments. ADMIN can record/refund/adjust. Reads scoped.
 * No PUT/DELETE on payments (no silent overwrite; corrections are new rows).
 */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public PaymentResponse recordPayment(@Valid @RequestBody PaymentRequest request,
                                         @AuthenticationPrincipal UserPrincipal principal) {
        return paymentService.recordPayment(request, principal);
    }

    @PostMapping("/{id}/refund")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public PaymentResponse refund(@PathVariable Long id, @Valid @RequestBody RefundRequest request,
                                  @AuthenticationPrincipal UserPrincipal principal) {
        return paymentService.refund(id, request, principal);
    }

    @PostMapping("/assignment/{assignmentId}/adjustment")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public PaymentResponse adjustment(@PathVariable Long assignmentId, @Valid @RequestBody AdjustmentRequest request,
                                      @AuthenticationPrincipal UserPrincipal principal) {
        return paymentService.adjustment(assignmentId, request, principal);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @feeAccessService.isPaymentOwner(authentication.principal, #id)")
    public PaymentResponse getById(@PathVariable Long id) {
        return paymentService.findById(id);
    }

    @GetMapping("/assignment/{assignmentId}")
    @PreAuthorize("hasRole('ADMIN') or @feeAccessService.isAssignmentOwner(authentication.principal, #assignmentId)")
    public Page<PaymentResponse> byAssignment(@PathVariable Long assignmentId, @PageableDefault(size = 20) Pageable pageable) {
        return paymentService.byAssignment(assignmentId, pageable);
    }

    @GetMapping("/assignment/{assignmentId}/history")
    @PreAuthorize("hasRole('ADMIN') or @feeAccessService.isAssignmentOwner(authentication.principal, #assignmentId)")
    public List<PaymentResponse> history(@PathVariable Long assignmentId) {
        return paymentService.history(assignmentId);
    }

    @GetMapping("/student/{studentId}")
    @PreAuthorize("hasRole('ADMIN') or @feeAccessService.isStudentSelfOrAdmin(authentication.principal, #studentId)")
    public Page<PaymentResponse> byStudent(@PathVariable Long studentId, @PageableDefault(size = 20) Pageable pageable) {
        return paymentService.byStudent(studentId, pageable);
    }
}
