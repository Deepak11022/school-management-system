package com.school.management.controller;

import com.school.management.dto.AttendanceRequest;
import com.school.management.dto.AttendanceResponse;
import com.school.management.dto.AttendanceSummaryResponse;
import com.school.management.dto.AttendanceUpdateRequest;
import com.school.management.dto.BulkAttendanceRequest;
import com.school.management.dto.BulkAttendanceResultResponse;
import com.school.management.entity.AttendanceStatus;
import com.school.management.repository.StudentRepository;
import com.school.management.security.UserPrincipal;
import com.school.management.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final StudentRepository studentRepository;

    public AttendanceController(AttendanceService attendanceService, StudentRepository studentRepository) {
        this.attendanceService = attendanceService;
        this.studentRepository = studentRepository;
    }

    // ---------- mark ----------

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public AttendanceResponse create(@Valid @RequestBody AttendanceRequest request,
                                     @AuthenticationPrincipal UserPrincipal principal) {
        return attendanceService.create(request, principal);
    }

    @PostMapping("/bulk")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public BulkAttendanceResultResponse createBulk(@Valid @RequestBody BulkAttendanceRequest request,
                                                   @AuthenticationPrincipal UserPrincipal principal) {
        return attendanceService.createBulk(request, principal);
    }

    // ---------- read ----------

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public Page<AttendanceResponse> list(@RequestParam(required = false) Long sectionId,
                                         @RequestParam(required = false) Long studentId,
                                         @RequestParam(required = false) Long subjectId,
                                         @RequestParam(required = false) AttendanceStatus status,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                         @PageableDefault(size = 20, sort = "attendanceDate", direction = Sort.Direction.DESC) Pageable pageable,
                                         @AuthenticationPrincipal UserPrincipal principal) {
        return attendanceService.list(sectionId, studentId, subjectId, status, from, to, pageable, principal);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public AttendanceResponse getById(@PathVariable Long id,
                                      @AuthenticationPrincipal UserPrincipal principal) {
        return attendanceService.findById(id, principal);
    }

    // ---------- update ----------

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public AttendanceResponse update(@PathVariable Long id,
                                     @Valid @RequestBody AttendanceUpdateRequest request,
                                     @AuthenticationPrincipal UserPrincipal principal) {
        return attendanceService.replace(id, request, principal);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public AttendanceResponse patch(@PathVariable Long id,
                                    @Valid @RequestBody AttendanceUpdateRequest request,
                                    @AuthenticationPrincipal UserPrincipal principal) {
        return attendanceService.update(id, request, principal);
    }

    // ---------- delete (ADMIN only) ----------

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        attendanceService.delete(id);
    }

    // ---------- section reports ----------

    @GetMapping("/section/{sectionId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public Page<AttendanceResponse> bySection(@PathVariable Long sectionId,
                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                              @PageableDefault(size = 20, sort = "attendanceDate", direction = Sort.Direction.DESC) Pageable pageable,
                                              @AuthenticationPrincipal UserPrincipal principal) {
        return attendanceService.bySection(sectionId, from, to, pageable, principal);
    }

    @GetMapping("/section/{sectionId}/date/{date}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public List<AttendanceResponse> bySectionAndDate(@PathVariable Long sectionId,
                                                     @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                                     @AuthenticationPrincipal UserPrincipal principal) {
        return attendanceService.bySectionAndDate(sectionId, date, principal);
    }

    @GetMapping("/section/{sectionId}/summary")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    public AttendanceSummaryResponse sectionSummary(@PathVariable Long sectionId,
                                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                                    @AuthenticationPrincipal UserPrincipal principal) {
        return attendanceService.sectionSummary(sectionId, from, to, principal);
    }

    // ---------- student reports ----------

    @GetMapping("/student/{studentId}")
    @PreAuthorize("isAuthenticated()")
    public Page<AttendanceResponse> byStudent(@PathVariable Long studentId,
                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                              @PageableDefault(size = 20, sort = "attendanceDate", direction = Sort.Direction.DESC) Pageable pageable,
                                              @AuthenticationPrincipal UserPrincipal principal) {
        return attendanceService.byStudent(studentId, from, to, pageable, principal);
    }

    @GetMapping("/student/{studentId}/summary")
    @PreAuthorize("isAuthenticated()")
    public AttendanceSummaryResponse studentSummary(@PathVariable Long studentId,
                                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                                    @AuthenticationPrincipal UserPrincipal principal) {
        return attendanceService.studentSummary(studentId, from, to, principal);
    }

    @GetMapping("/student/{studentId}/monthly")
    @PreAuthorize("isAuthenticated()")
    public AttendanceSummaryResponse studentMonthly(@PathVariable Long studentId,
                                                    @RequestParam int year,
                                                    @RequestParam int month,
                                                    @AuthenticationPrincipal UserPrincipal principal) {
        return attendanceService.studentMonthly(studentId, year, month, principal);
    }

    /** STUDENT: own attendance history. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public Page<AttendanceResponse> myAttendance(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                                 @PageableDefault(size = 20, sort = "attendanceDate", direction = Sort.Direction.DESC) Pageable pageable,
                                                 @AuthenticationPrincipal UserPrincipal principal) {
        Long ownStudentId = studentRepository.findByUser_Id(principal.getId())
                .map(com.school.management.entity.Student::getId)
                .orElseThrow(() -> new com.school.management.exception.ResourceNotFoundException(
                        "No student profile linked to current user"));
        return attendanceService.byStudent(ownStudentId, from, to, pageable, principal);
    }
}
