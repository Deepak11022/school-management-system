package com.school.management.service;

import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.entity.Teacher;
import com.school.management.repository.TeacherRepository;
import com.school.management.security.UserPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * Student data-ownership / authorization checks (Phase 3, IDOR prevention),
 * enforced in the service layer in addition to @PreAuthorize role checks.
 *
 * Rules:
 * - ADMIN      -> may read any student.
 * - STUDENT    -> may read ONLY their own student profile (student.user_id == principal.id).
 * - TEACHER    -> may read permitted student records (see {@link #isTeacherPermitted}).
 * - others     -> denied.
 *
 * Writes remain admin-only at the controller; these checks are for read access.
 */
@Service
public class StudentAccessService {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_TEACHER = "TEACHER";
    public static final String ROLE_STUDENT = "STUDENT";

    private final TeacherRepository teacherRepository;

    public StudentAccessService(TeacherRepository teacherRepository) {
        this.teacherRepository = teacherRepository;
    }

    public boolean isAdmin(UserPrincipal principal) {
        return hasRole(principal, ROLE_ADMIN);
    }

    public boolean isTeacher(UserPrincipal principal) {
        return hasRole(principal, ROLE_TEACHER);
    }

    public boolean isStudent(UserPrincipal principal) {
        return hasRole(principal, ROLE_STUDENT);
    }

    /** true only when STUDENT (and not also admin) - restrict listing to own record. */
    public boolean isStudentOnly(UserPrincipal principal) {
        return isStudent(principal) && !isAdmin(principal);
    }

    private boolean hasRole(UserPrincipal principal, String role) {
        return principal != null && role.equals(principal.getRoleName());
    }

    /** The student's linked login user id equals the caller id. */
    public boolean isStudentOwner(UserPrincipal principal, Student student) {
        return principal != null
                && student != null
                && student.getUser() != null
                && Objects.equals(student.getUser().getId(), principal.getId());
    }

    /**
     * Is this teacher permitted to read this student record?
     * Phase 4: a TEACHER (active, linked `teachers` profile) may read a student
     * ONLY if the student's section is in the teacher's assigned `teacher_sections`.
     * Read-only; no admin writes. Unassigned -> denied (IDOR-safe).
     */
    public boolean isTeacherPermitted(UserPrincipal principal, Student student) {
        if (principal == null || principal.getId() == null || student == null) {
            return false;
        }
        var teacherOpt = teacherRepository.findByUser_Id(principal.getId());
        if (teacherOpt.isEmpty()) {
            return false;
        }
        Teacher teacher = teacherOpt.get();
        if (!Boolean.TRUE.equals(teacher.getActive())) {
            return false; // deactivated teachers see nothing
        }
        Section section = student.getSection();
        if (section == null) {
            return false; // student not in any section -> no teacher-assigned access
        }
        // Phase 4: teacher_sections mapping now exists. Teacher permitted ONLY for assigned sections.
        return teacher.getSections().stream().anyMatch(s -> s.getId().equals(section.getId()));
    }

    /** Phase 4 helper. */
    public java.util.Optional<Teacher> findTeacher(Long teacherId) {
        return teacherRepository.findById(teacherId);
    }

    public boolean canReadStudent(UserPrincipal principal, Student student) {
        if (principal == null || student == null) {
            return false;
        }
        if (isAdmin(principal)) {
            return true;
        }
        if (isStudent(principal)) {
            return isStudentOwner(principal, student);
        }
        if (isTeacher(principal)) {
            return isTeacherPermitted(principal, student);
        }
        return false;
    }

    public void assertCanReadStudent(UserPrincipal principal, Student student) {
        if (!canReadStudent(principal, student)) {
            throw new AccessDeniedException("Access denied: you may not access this student record");
        }
    }

    /** Alias used by the student service for a single-record read check. */
    public void requireCanAccessStudent(UserPrincipal principal, Student student) {
        assertCanReadStudent(principal, student);
    }

    /** Predicate form used to filter student collections by the caller's read access. */
    public Predicate<Student> canAccessStudent(UserPrincipal principal) {
        return student -> canReadStudent(principal, student);
    }

    /**
     * Section-level read access: ADMIN may read any section; a TEACHER may read
     * only sections assigned to their (active) teacher profile.
     */
    public void requireCanAccessSection(UserPrincipal principal, Long sectionId) {
        if (principal == null || sectionId == null) {
            throw new AccessDeniedException("Access denied: you may not access this section");
        }
        if (isAdmin(principal)) {
            return;
        }
        if (isTeacher(principal)) {
            var teacherOpt = teacherRepository.findByUser_Id(principal.getId());
            if (teacherOpt.isPresent()) {
                Teacher teacher = teacherOpt.get();
                boolean permitted = Boolean.TRUE.equals(teacher.getActive())
                        && teacher.getSections().stream().anyMatch(s -> sectionId.equals(s.getId()));
                if (permitted) {
                    return;
                }
            }
        }
        throw new AccessDeniedException("Access denied: you may not access this section");
    }
}
