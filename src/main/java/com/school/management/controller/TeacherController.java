package com.school.management.controller;

import com.school.management.dto.AssignSectionsRequest;
import com.school.management.dto.AssignSubjectsRequest;
import com.school.management.dto.SectionResponse;
import com.school.management.dto.StudentResponse;
import com.school.management.dto.SubjectResponse;
import com.school.management.dto.TeacherRequest;
import com.school.management.dto.TeacherResponse;
import com.school.management.security.UserPrincipal;
import com.school.management.service.StudentService;
import com.school.management.service.TeacherService;
import jakarta.validation.Valid;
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

import java.util.List;

@RestController
@RequestMapping("/api/teachers")
public class TeacherController {

    private final TeacherService teacherService;
    private final StudentService studentService;

    public TeacherController(TeacherService teacherService, StudentService studentService) {
        this.teacherService = teacherService;
        this.studentService = studentService;
    }

    // ---------- reads ----------

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<TeacherResponse> getAllTeachers(@RequestParam(required = false) Boolean active) {
        return teacherService.findAll(active);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('TEACHER')")
    public TeacherResponse getMyProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return teacherService.findOwnProfile(principal);
    }

    @GetMapping("/search")
    @PreAuthorize("hasRole('ADMIN')")
    public List<TeacherResponse> searchTeachers(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Long sectionId,
            @RequestParam(required = false) Long subjectId) {
        return teacherService.search(name, employeeId, email, active, sectionId, subjectId);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @teacherService.isTeacherSelfOrAdmin(authentication.principal, #id)")
    public TeacherResponse getTeacherById(@PathVariable Long id,
                                          @AuthenticationPrincipal UserPrincipal principal) {
        return teacherService.findById(id, principal);
    }

    // ---------- writes (ADMIN only) ----------

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public TeacherResponse createTeacher(@Valid @RequestBody TeacherRequest request) {
        return teacherService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TeacherResponse updateTeacher(@PathVariable Long id,
                                         @Valid @RequestBody TeacherRequest request) {
        return teacherService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteTeacher(@PathVariable Long id) {
        teacherService.delete(id);
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public TeacherResponse deactivateTeacher(@PathVariable Long id) {
        return teacherService.deactivate(id);
    }

    @PatchMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public TeacherResponse activateTeacher(@PathVariable Long id) {
        return teacherService.activate(id);
    }

    // ---------- assignments (Step 3, ADMIN only) ----------

    @PutMapping("/{id}/sections")
    @PreAuthorize("hasRole('ADMIN')")
    public TeacherResponse assignSections(@PathVariable Long id,
                                          @RequestBody AssignSectionsRequest request) {
        return teacherService.assignSections(id, request);
    }

    @PutMapping("/{id}/subjects")
    @PreAuthorize("hasRole('ADMIN')")
    public TeacherResponse assignSubjects(@PathVariable Long id,
                                          @RequestBody AssignSubjectsRequest request) {
        return teacherService.assignSubjects(id, request);
    }

    @GetMapping("/{id}/sections")
    @PreAuthorize("hasRole('ADMIN') or @teacherService.isTeacherSelfOrAdmin(authentication.principal, #id)")
    public List<SectionResponse> getAssignedSections(@PathVariable Long id) {
        return teacherService.assignedSections(id);
    }

    @GetMapping("/{id}/subjects")
    @PreAuthorize("hasRole('ADMIN') or @teacherService.isTeacherSelfOrAdmin(authentication.principal, #id)")
    public List<SubjectResponse> getAssignedSubjects(@PathVariable Long id) {
        return teacherService.assignedSubjects(id);
    }

    /** Students belonging to this teacher's assigned sections. */
    @GetMapping("/{id}/students")
    @PreAuthorize("hasRole('ADMIN') or @teacherService.isTeacherSelfOrAdmin(authentication.principal, #id)")
    public List<StudentResponse> getAssignedStudents(@PathVariable Long id,
                                                     @AuthenticationPrincipal UserPrincipal principal) {
        return studentService.findAssignedStudents(id, principal);
    }
}
