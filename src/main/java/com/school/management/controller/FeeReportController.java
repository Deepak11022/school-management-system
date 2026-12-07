package com.school.management.controller;

import com.school.management.dto.CollectionReportResponse;
import com.school.management.dto.FeeSummaryResponse;
import com.school.management.dto.OverdueFeeResponse;
import com.school.management.dto.PendingFeeResponse;
import com.school.management.dto.StudentFeeLedgerResponse;
import com.school.management.repository.StudentRepository;
import com.school.management.security.UserPrincipal;
import com.school.management.service.FeeReportService;
import com.school.management.service.StudentFeeLedgerService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Fee ledger + reports. */
@RestController
@RequestMapping("/api/fees")
public class FeeReportController {

    private final StudentFeeLedgerService ledgerService;
    private final FeeReportService reportService;
    private final StudentRepository studentRepository;

    public FeeReportController(StudentFeeLedgerService ledgerService, FeeReportService reportService, StudentRepository studentRepository) {
        this.ledgerService = ledgerService;
        this.reportService = reportService;
        this.studentRepository = studentRepository;
    }

    @GetMapping("/assignment/{id}/ledger")
    @PreAuthorize("hasRole('ADMIN') or @feeAccessService.isAssignmentOwner(authentication.principal, #id)")
    public StudentFeeLedgerResponse assignmentLedger(@PathVariable Long id) {
        return ledgerService.ledger(id);
    }

    @GetMapping("/student/{studentId}/ledger")
    @PreAuthorize("hasRole('ADMIN') or @feeAccessService.isStudentSelfOrAdmin(authentication.principal, #studentId)")
    public List<StudentFeeLedgerResponse> studentLedger(@PathVariable Long studentId) {
        return ledgerService.studentLedger(studentId);
    }

    @GetMapping("/student/{studentId}/summary")
    @PreAuthorize("hasRole('ADMIN') or @feeAccessService.isStudentSelfOrAdmin(authentication.principal, #studentId)")
    public FeeSummaryResponse studentSummary(@PathVariable Long studentId,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.studentSummary(studentId, from, to);
    }

    /** STUDENT own ledger/summary. */
    @GetMapping("/me/ledger")
    @PreAuthorize("hasRole('STUDENT')")
    public List<StudentFeeLedgerResponse> myLedger(@AuthenticationPrincipal UserPrincipal principal) {
        Long ownStudentId = studentRepository.findByUser_Id(principal.getId())
                .map(com.school.management.entity.Student::getId)
                .orElseThrow(() -> new com.school.management.exception.ResourceNotFoundException("No student profile linked to current user"));
        return ledgerService.studentLedger(ownStudentId);
    }

    @GetMapping("/reports/class/{classId}/collection")
    @PreAuthorize("hasRole('ADMIN')")
    public CollectionReportResponse classCollection(@PathVariable Long classId,
                                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.classCollection(classId, from, to);
    }

    @GetMapping("/reports/section/{sectionId}")
    @PreAuthorize("hasRole('ADMIN')")
    public FeeSummaryResponse sectionSummary(@PathVariable Long sectionId,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.sectionSummary(sectionId, from, to);
    }

    @GetMapping("/reports/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public List<PendingFeeResponse> pending(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf) {
        return reportService.pending(asOf);
    }

    @GetMapping("/reports/overdue")
    @PreAuthorize("hasRole('ADMIN')")
    public List<OverdueFeeResponse> overdue(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf) {
        return reportService.overdue(asOf);
    }
}
