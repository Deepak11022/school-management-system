package com.school.management.service;

import com.school.management.dto.AttendanceRequest;
import com.school.management.dto.AttendanceResponse;
import com.school.management.dto.AttendanceSummaryResponse;
import com.school.management.dto.AttendanceUpdateRequest;
import com.school.management.dto.BulkAttendanceRequest;
import com.school.management.dto.BulkAttendanceResultResponse;
import com.school.management.entity.Attendance;
import com.school.management.entity.AttendanceStatus;
import com.school.management.entity.SchoolClass;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.entity.Subject;
import com.school.management.entity.User;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.AttendanceRepository;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.SubjectRepository;
import com.school.management.repository.UserRepository;
import com.school.management.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Phase 5 Attendance service. Daily one-per-student; duplicate prevention
 * (app + DB UNIQUE); section/student consistency; teacher assignment checks;
 * 7-day teacher editing window; admin override; @Version optimistic locking.
 */
@Service
public class AttendanceService {

    public static final AttendanceStatus DEFAULT_STATUS = AttendanceStatus.PRESENT;

    private final AttendanceRepository attendanceRepository;
    private final StudentRepository studentRepository;
    private final SectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;
    private final AttendanceAccessService accessService;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             StudentRepository studentRepository,
                             SectionRepository sectionRepository,
                             SubjectRepository subjectRepository,
                             UserRepository userRepository,
                             AttendanceAccessService accessService) {
        this.attendanceRepository = attendanceRepository;
        this.studentRepository = studentRepository;
        this.sectionRepository = sectionRepository;
        this.subjectRepository = subjectRepository;
        this.userRepository = userRepository;
        this.accessService = accessService;
    }

    // ---------- single create ----------

    @Transactional
    public AttendanceResponse create(AttendanceRequest request, UserPrincipal caller) {
        Student student = findStudent(request.studentId());
        Section section = findSection(request.sectionId());
        validateStudentInSection(student, section);
        Subject subject = resolveSubject(request.subjectId());
        LocalDate date = requireNonFuture(request.attendanceDate());

        accessService.assertCanManageSection(caller, section);
        if (accessService.isTeacher(caller) && !accessService.isAdmin(caller)
                && date.isBefore(LocalDate.now().minusDays(AttendanceAccessService.TEACHER_EDIT_WINDOW_DAYS))) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Teacher editing window is " + AttendanceAccessService.TEACHER_EDIT_WINDOW_DAYS + " days");
        }

        if (attendanceRepository.existsByStudent_IdAndAttendanceDate(student.getId(), date)) {
            throw new DuplicateResourceException(
                    "Attendance already exists for student " + student.getId() + " on " + date);
        }

        Attendance a = new Attendance();
        a.setStudent(student);
        a.setSection(section);
        a.setSubject(subject);
        a.setAttendanceDate(date);
        a.setStatus(request.status() != null ? request.status() : DEFAULT_STATUS);
        a.setRemarks(normalize(request.remarks()));
        a.setMarkedBy(currentUser(caller));

        return toResponse(attendanceRepository.save(a));
    }

    // ---------- bulk (transactional all-or-nothing) ----------

    @Transactional
    public BulkAttendanceResultResponse createBulk(BulkAttendanceRequest request, UserPrincipal caller) {
        Section section = findSection(request.sectionId());
        LocalDate date = requireNonFuture(request.attendanceDate());
        Subject subject = resolveSubject(request.subjectId());
        accessService.assertCanManageSection(caller, section);
        if (accessService.isTeacher(caller) && !accessService.isAdmin(caller)
                && date.isBefore(LocalDate.now().minusDays(AttendanceAccessService.TEACHER_EDIT_WINDOW_DAYS))) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Teacher editing window is " + AttendanceAccessService.TEACHER_EDIT_WINDOW_DAYS + " days");
        }

        // reject duplicate student entries in same request
        Set<Long> seen = new HashSet<>();
        for (var e : request.entries()) {
            if (!seen.add(e.studentId())) {
                throw new IllegalArgumentException("Duplicate student entry in request: " + e.studentId());
            }
        }

        AttendanceStatus fallback = request.defaultStatus() != null ? request.defaultStatus() : DEFAULT_STATUS;
        List<Attendance> toSave = new ArrayList<>();
        for (var e : request.entries()) {
            Student student = findStudent(e.studentId());
            validateStudentInSection(student, section);
            if (attendanceRepository.existsByStudent_IdAndAttendanceDate(student.getId(), date)) {
                throw new DuplicateResourceException(
                        "Attendance already exists for student " + student.getId() + " on " + date);
            }
            Attendance a = new Attendance();
            a.setStudent(student);
            a.setSection(section);
            a.setSubject(subject);
            a.setAttendanceDate(date);
            a.setStatus(e.status() != null ? e.status() : fallback);
            a.setRemarks(normalize(e.remarks()));
            a.setMarkedBy(currentUser(caller));
            toSave.add(a);
        }

        attendanceRepository.saveAll(toSave); // @Transactional all-or-nothing
        return new BulkAttendanceResultResponse(section.getId(), date, toSave.size(), toSave.size(), List.of(), List.of());
    }

    // ---------- reads ----------

    @Transactional(readOnly = true)
    public AttendanceResponse findById(Long id, UserPrincipal caller) {
        Attendance a = findEntity(id);
        if (!(accessService.isAdmin(caller)
                || accessService.canReadStudent(caller, a.getStudent())
                || accessService.canReadSection(caller, a.getSection()))) {
            throw new org.springframework.security.access.AccessDeniedException("Access denied: attendance record");
        }
        return toResponse(a);
    }

    @Transactional(readOnly = true)
    public Page<AttendanceResponse> list(Long sectionId, Long studentId, Long subjectId,
                                         AttendanceStatus status, LocalDate from, LocalDate to,
                                         Pageable pageable, UserPrincipal caller) {
        Page<Attendance> page = attendanceRepository.search(sectionId, studentId, subjectId, status, from, to, pageable);
        // ownership filtering (don't trust caller-supplied ids); no IDOR
        java.util.function.Predicate<Attendance> readable = a ->
                accessService.isAdmin(caller)
                        || accessService.canReadStudent(caller, a.getStudent())
                        || accessService.canReadSection(caller, a.getSection());
        java.util.List<AttendanceResponse> content = page.getContent().stream()
                .filter(readable).map(this::toResponse).toList();
        return new org.springframework.data.domain.PageImpl<>(content, pageable, page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> bySectionAndDate(Long sectionId, LocalDate date, UserPrincipal caller) {
        Section section = findSection(sectionId);
        accessService.assertCanManageSection(caller, section); // reuse assigned check; admin ok
        // for reads allow canReadSection
        if (!(accessService.isAdmin(caller) || accessService.canReadSection(caller, section))) {
            throw new org.springframework.security.access.AccessDeniedException("Access denied: section attendance");
        }
        return attendanceRepository.findBySection_IdAndAttendanceDateOrderByStudent_FirstNameAscStudent_LastNameAsc(
                        sectionId, date)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<AttendanceResponse> bySection(Long sectionId, LocalDate from, LocalDate to,
                                              Pageable pageable, UserPrincipal caller) {
        Section section = findSection(sectionId);
        if (!(accessService.isAdmin(caller) || accessService.canReadSection(caller, section))) {
            throw new org.springframework.security.access.AccessDeniedException("Access denied: section attendance");
        }
        Page<Attendance> page = (from != null && to != null)
                ? attendanceRepository.findBySection_IdAndAttendanceDateBetween(sectionId, from, to, pageable)
                : attendanceRepository.findBySection_Id(sectionId, pageable);
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<AttendanceResponse> byStudent(Long studentId, LocalDate from, LocalDate to,
                                              Pageable pageable, UserPrincipal caller) {
        Student student = findStudent(studentId);
        accessService.assertCanReadStudent(caller, student);
        Page<Attendance> page = (from != null && to != null)
                ? attendanceRepository.search(null, studentId, null, null, from, to, pageable)
                : attendanceRepository.findByStudent_Id(studentId, pageable);
        return page.map(this::toResponse);
    }

    // ---------- updates ----------

    @Transactional
    public AttendanceResponse update(Long id, AttendanceUpdateRequest request, UserPrincipal caller) {
        Attendance a = findEntity(id);
        accessService.assertCanManageAttendance(caller, a);
        if (request.status() != null) a.setStatus(request.status());
        if (request.remarks() != null) a.setRemarks(normalize(request.remarks()));
        a.setMarkedBy(currentUser(caller));
        return toResponse(attendanceRepository.save(a)); // @Version optimistic locking
    }

    /** PUT full replacement of status+remarks (student/section/date immutable here). */
    @Transactional
    public AttendanceResponse replace(Long id, AttendanceUpdateRequest request, UserPrincipal caller) {
        Attendance a = findEntity(id);
        accessService.assertCanManageAttendance(caller, a);
        a.setStatus(request.status() != null ? request.status() : DEFAULT_STATUS);
        a.setRemarks(normalize(request.remarks()));
        a.setMarkedBy(currentUser(caller));
        return toResponse(attendanceRepository.save(a));
    }

    // ---------- delete (ADMIN only; enforced at controller) ----------

    @Transactional
    public void delete(Long id) {
        attendanceRepository.delete(findEntity(id));
    }

    // ---------- summaries / reports ----------

    @Transactional(readOnly = true)
    public AttendanceSummaryResponse studentSummary(Long studentId, LocalDate from, LocalDate to, UserPrincipal caller) {
        Student student = findStudent(studentId);
        accessService.assertCanReadStudent(caller, student);
        LocalDate[] range = range(from, to);
        List<Object[]> rows = attendanceRepository.countByStudentAndStatus(studentId, range[0], range[1]);
        return summarize("STUDENT", studentId, range[0], range[1], rows);
    }

    /** "Monthly student attendance summary." */
    @Transactional(readOnly = true)
    public AttendanceSummaryResponse studentMonthly(Long studentId, int year, int month, UserPrincipal caller) {
        LocalDate from = LocalDate.of(year, month, 1);
        LocalDate to = from.plusMonths(1).minusDays(1);
        return studentSummary(studentId, from, to, caller);
    }

    @Transactional(readOnly = true)
    public AttendanceSummaryResponse sectionSummary(Long sectionId, LocalDate from, LocalDate to, UserPrincipal caller) {
        Section section = findSection(sectionId);
        if (!(accessService.isAdmin(caller) || accessService.canReadSection(caller, section))) {
            throw new org.springframework.security.access.AccessDeniedException("Access denied: section summary");
        }
        LocalDate[] range = range(from, to);
        List<Object[]> rows = attendanceRepository.countBySectionAndStatus(sectionId, range[0], range[1]);
        return summarize("SECTION", sectionId, range[0], range[1], rows);
    }

    // ---------- helpers ----------

    private AttendanceSummaryResponse summarize(String scopeType, Long scopeId, LocalDate from, LocalDate to,
                                                List<Object[]> rows) {
        Map<String, Long> counts = new HashMap<>();
        long total = 0;
        for (Object[] row : rows) {
            String status = String.valueOf(row[0]);
            long cnt = ((Number) row[1]).longValue();
            counts.merge(status, cnt, Long::sum);
            total += cnt;
        }
        long present = counts.getOrDefault("PRESENT", 0L);
        long absent = counts.getOrDefault("ABSENT", 0L);
        long late = counts.getOrDefault("LATE", 0L);
        long excused = counts.getOrDefault("EXCUSED", 0L);
        long halfDay = counts.getOrDefault("HALF_DAY", 0L);
        long onLeave = counts.getOrDefault("ON_LEAVE", 0L);
        double attended = present * AttendanceStatus.PRESENT.attendanceWeight()
                + late * AttendanceStatus.LATE.attendanceWeight()
                + halfDay * AttendanceStatus.HALF_DAY.attendanceWeight();
        double percentage = total == 0 ? 0.0 : (100.0 * attended / total);
        return new AttendanceSummaryResponse(scopeId, scopeType, from, to, total,
                present, absent, late, excused, halfDay, onLeave, round2(percentage));
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private LocalDate[] range(LocalDate from, LocalDate to) {
        LocalDate f = from != null ? from : LocalDate.of(1970, 1, 1);
        LocalDate t = to != null ? to : LocalDate.now();
        return new LocalDate[]{f, t};
    }

    private Attendance findEntity(Long id) {
        return attendanceRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance with id " + id + " was not found"));
    }

    private Student findStudent(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student with id " + id + " was not found"));
    }

    private Section findSection(Long id) {
        return sectionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Section with id " + id + " was not found"));
    }

    private Subject resolveSubject(Long subjectId) {
        if (subjectId == null) return null;
        return subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject with id " + subjectId + " was not found"));
    }

    private void validateStudentInSection(Student student, Section section) {
        Section s = student.getSection();
        if (s == null || !s.getId().equals(section.getId())) {
            throw new IllegalArgumentException(
                    "Student " + student.getId() + " does not belong to section " + section.getId());
        }
    }

    private LocalDate requireNonFuture(LocalDate date) {
        if (date == null) throw new IllegalArgumentException("Attendance date is required");
        if (date.isAfter(LocalDate.now())) throw new IllegalArgumentException("Attendance date cannot be in the future");
        return date;
    }

    private User currentUser(UserPrincipal caller) {
        if (caller == null || caller.getId() == null) return null;
        return userRepository.findById(caller.getId()).orElse(null);
    }

    private String normalize(String v) {
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    private AttendanceResponse toResponse(Attendance a) {
        Student s = a.getStudent();
        Section sec = a.getSection();
        SchoolClass cls = sec != null ? sec.getSchoolClass() : null;
        Subject subj = a.getSubject();
        User marked = a.getMarkedBy();
        return new AttendanceResponse(
                a.getId(),
                s != null ? s.getId() : null,
                s != null ? joinName(s.getFirstName(), s.getLastName()) : null,
                s != null ? s.getAdmissionNumber() : null,
                sec != null ? sec.getId() : null,
                sec != null ? sec.getSectionName() : null,
                cls != null ? cls.getId() : null,
                cls != null ? cls.getClassName() : null,
                subj != null ? subj.getId() : null,
                subj != null ? subj.getSubjectName() : null,
                marked != null ? marked.getId() : null,
                marked != null ? marked.getUsername() : null,
                a.getAttendanceDate(),
                a.getStatus(),
                a.getRemarks(),
                a.getCreatedAt(),
                a.getUpdatedAt(),
                a.getVersion()
        );
    }

    private String joinName(String first, String last) {
        if (first == null && last == null) return null;
        if (last == null) return first;
        if (first == null) return last;
        return first + " " + last;
    }
}
