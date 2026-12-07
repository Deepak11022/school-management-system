package com.school.management.service;

import com.school.management.entity.ExamSubject;
import com.school.management.entity.Examination;
import com.school.management.entity.Student;
import com.school.management.entity.Teacher;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.TeacherRepository;
import com.school.management.security.UserPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.Objects;

/** Phase 7 exam authorization. ADMIN full; TEACHER assigned section+subject; STUDENT own published only. */
@Service
public class ExamAccessService {

    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;

    public ExamAccessService(TeacherRepository teacherRepository, StudentRepository studentRepository) {
        this.teacherRepository = teacherRepository;
        this.studentRepository = studentRepository;
    }

    public boolean isAdmin(UserPrincipal p) { return p != null && "ADMIN".equals(p.getRoleName()); }
    public boolean isTeacher(UserPrincipal p) { return p != null && "TEACHER".equals(p.getRoleName()); }
    public boolean isStudent(UserPrincipal p) { return p != null && "STUDENT".equals(p.getRoleName()); }

    public boolean ownsStudent(UserPrincipal p, Student s) {
        return p != null && s != null && s.getUser() != null && Objects.equals(s.getUser().getId(), p.getId());
    }

    public boolean isAssignTeacherToExamSubject(UserPrincipal p, ExamSubject es) {
        if (es == null || !isTeacher(p)) return false;
        var teacherOpt = teacherRepository.findByUser_Id(p.getId());
        if (teacherOpt.isEmpty()) return false;
        Teacher t = teacherOpt.get();
        if (!Boolean.TRUE.equals(t.getActive())) return false;
        boolean sectionOk = es.getExamination().getSection() == null
                || t.getSections().stream().anyMatch(s -> s.getId().equals(es.getExamination().getSection().getId()));
        boolean subjectOk = t.getSubjects().stream().anyMatch(s -> s.getId().equals(es.getSubject().getId()));
        return sectionOk && subjectOk;
    }

    public boolean canEnterMarks(UserPrincipal p, ExamSubject es) {
        if (p == null || es == null) return false;
        if (isAdmin(p)) return true;
        return isAssignTeacherToExamSubject(p, es);
    }

    public void assertCanEnterMarks(UserPrincipal p, ExamSubject es) {
        if (!canEnterMarks(p, es)) {
            throw new AccessDeniedException("Access denied: teacher not assigned to this exam section/subject");
        }
    }

    /** Can read a student's result? ADMIN all; teacher if student's section is assigned; student own only. */
    public boolean canReadStudentResult(UserPrincipal p, Student s) {
        if (p == null || s == null) return false;
        if (isAdmin(p)) return true;
        if (isStudent(p)) return ownsStudent(p, s);
        if (isTeacher(p)) {
            var teacherOpt = teacherRepository.findByUser_Id(p.getId());
            return teacherOpt.isPresent() && Boolean.TRUE.equals(teacherOpt.get().getActive())
                    && s.getSection() != null
                    && teacherOpt.get().getSections().stream().anyMatch(sec -> sec.getId().equals(s.getSection().getId()));
        }
        return false;
    }

    public void assertCanReadStudentResult(UserPrincipal p, Student s) {
        if (!canReadStudentResult(p, s)) throw new AccessDeniedException("Access denied: result ownership");
    }

    /** SpEL-friendly by id (used in @PreAuthorize). */
    public boolean canReadStudentResultById(UserPrincipal p, Long studentId) {
        if (p == null || studentId == null) return false;
        if (isAdmin(p)) return true;
        if (isStudent(p)) {
            Student own = ownStudent(p);
            return own != null && own.getId().equals(studentId);
        }
        if (isTeacher(p)) {
            var ts = teacherRepository.findByUser_Id(p.getId());
            return ts.isPresent() && Boolean.TRUE.equals(ts.get().getActive())
                    && studentRepository.findById(studentId)
                    .map(s -> s.getSection() != null && ts.get().getSections().stream()
                            .anyMatch(sec -> sec.getId().equals(s.getSection().getId())))
                    .orElse(false);
        }
        return false;
    }

    public boolean canReadExamination(UserPrincipal p, Examination exam) {
        return isAdmin(p) || isTeacher(p) || (isStudent(p) && exam != null && exam.getStatus() != null);
    }

    /** Resolve the caller's own student profile (STUDENT). */
    public Student ownStudent(UserPrincipal p) {
        if (p == null) return null;
        return studentRepository.findByUser_Id(p.getId()).orElse(null);
    }
}
