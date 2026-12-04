package com.school.management.service;

import com.school.management.entity.Attendance;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.security.UserPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Attendance authorization / IDOR prevention. Reuses {@link TeacherService}
 * for teacher-assigned-section checks. Service-layer + @PreAuthorize.
 */
@Service
public class AttendanceAccessService {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_TEACHER = "TEACHER";
    public static final String ROLE_STUDENT = "STUDENT";

    /** Teacher editing window (approved): 7 days. */
    public static final int TEACHER_EDIT_WINDOW_DAYS = 7;

    private final TeacherService teacherService;

    public AttendanceAccessService(TeacherService teacherService) {
        this.teacherService = teacherService;
    }

    public boolean isAdmin(UserPrincipal p) { return p != null && ROLE_ADMIN.equals(p.getRoleName()); }
    public boolean isTeacher(UserPrincipal p) { return p != null && ROLE_TEACHER.equals(p.getRoleName()); }
    public boolean isStudent(UserPrincipal p) { return p != null && ROLE_STUDENT.equals(p.getRoleName()); }

    public boolean isStudentOwner(UserPrincipal p, Student s) {
        return p != null && s != null && s.getUser() != null && Objects.equals(s.getUser().getId(), p.getId());
    }

    public boolean isTeacherAssignedSection(UserPrincipal p, Section section) {
        return section != null && isTeacher(p) && teacherService.isAssignedSection(p, section.getId());
    }

    /** Can read attendance for this student? */
    public boolean canReadStudent(UserPrincipal p, Student student) {
        if (p == null || student == null) return false;
        if (isAdmin(p)) return true;
        if (isStudent(p)) return isStudentOwner(p, student);
        if (isTeacher(p)) return isTeacherAssignedSection(p, student.getSection());
        return false;
    }

    /** Can mark attendance in this section? ADMIN always; TEACHER assigned-only. */
    public boolean canManageSection(UserPrincipal p, Section section) {
        if (section == null) return false;
        return isAdmin(p) || isTeacherAssignedSection(p, section);
    }

    /** Can read attendance in this section? ADMIN; TEACHER assigned; (STUDENT handled separately). */
    public boolean canReadSection(UserPrincipal p, Section section) {
        if (section == null) return false;
        return isAdmin(p) || isTeacherAssignedSection(p, section);
    }

    /** Within teacher editing window (admin unrestricted). */
    public boolean withinTeacherWindow(Attendance a) {
        LocalDate cutoff = LocalDate.now().minusDays(TEACHER_EDIT_WINDOW_DAYS);
        return a != null && a.getAttendanceDate() != null && !a.getAttendanceDate().isBefore(cutoff);
    }

    /** Can create/update attendance? */
    public boolean canManageAttendance(UserPrincipal p, Attendance a) {
        if (a == null) return false;
        if (!canManageSection(p, a.getSection())) return false;
        if (isAdmin(p)) return true;
        // teacher assigned -> within 7-day window
        return isTeacher(p) && withinTeacherWindow(a);
    }

    public void assertCanReadStudent(UserPrincipal p, Student s) {
        if (!canReadStudent(p, s)) throw new AccessDeniedException("Access denied: attendance/student");
    }

    public void assertCanManageSection(UserPrincipal p, Section s) {
        if (!canManageSection(p, s)) throw new AccessDeniedException("Access denied: section not assigned");
    }

    public void assertCanManageAttendance(UserPrincipal p, Attendance a) {
        if (!canManageAttendance(p, a)) {
            throw new AccessDeniedException(
                    "Access denied: not permitted to edit this attendance" + teacherWindowHint(p, a));
        }
    }

    private String teacherWindowHint(UserPrincipal p, Attendance a) {
        if (isTeacher(p) && a != null && !withinTeacherWindow(a)) {
            return " (teacher editing window is " + TEACHER_EDIT_WINDOW_DAYS + " days)";
        }
        return "";
    }
}
