package com.school.management.service;

import com.school.management.dto.BulkMarksRequest;
import com.school.management.dto.MarkEntryRequest;
import com.school.management.dto.StudentMarkResponse;
import com.school.management.entity.ExamParticipationStatus;
import com.school.management.entity.ExamStatus;
import com.school.management.entity.ExamSubject;
import com.school.management.entity.Examination;
import com.school.management.entity.Student;
import com.school.management.entity.StudentMark;
import com.school.management.entity.User;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.ExamParticipationRepository;
import com.school.management.repository.ExamSubjectRepository;
import com.school.management.repository.StudentMarkRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.UserRepository;
import com.school.management.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Marks entry. ADMIN unrestricted; TEACHER assigned section+subject only; no edits after publish. */
@Service
public class MarksService {

    private final StudentMarkRepository studentMarkRepository;
    private final ExamSubjectRepository examSubjectRepository;
    private final ExamParticipationRepository examParticipationRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final ExamAccessService accessService;
    private final GradeService gradeService;

    public MarksService(StudentMarkRepository studentMarkRepository, ExamSubjectRepository examSubjectRepository,
                        ExamParticipationRepository examParticipationRepository, StudentRepository studentRepository,
                        UserRepository userRepository, ExamAccessService accessService, GradeService gradeService) {
        this.studentMarkRepository = studentMarkRepository;
        this.examSubjectRepository = examSubjectRepository;
        this.examParticipationRepository = examParticipationRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.accessService = accessService;
        this.gradeService = gradeService;
    }

    @Transactional
    public List<StudentMarkResponse> bulkMarks(BulkMarksRequest r, UserPrincipal caller) {
        ExamSubject es = findExamSubject(r.examSubjectId());
        accessService.assertCanEnterMarks(caller, es);
        assertNotPublished(es.getExamination());

        Set<Long> seen = new HashSet<>();
        for (MarkEntryRequest e : r.entries()) {
            if (!seen.add(e.studentId())) throw new IllegalArgumentException("Duplicate student in marks request: " + e.studentId());
            validateEntry(es, e);
        }

        for (MarkEntryRequest e : r.entries()) {
            Student student = findStudent(e.studentId());
            validateParticipation(es, student);
            StudentMark m = studentMarkRepository.findByExamSubject_IdAndStudent_Id(es.getId(), student.getId())
                    .orElseGet(StudentMark::new);
            m.setExamSubject(es);
            m.setStudent(student);
            boolean absent = Boolean.TRUE.equals(e.isAbsent());
            m.setIsAbsent(absent);
            m.setMarksObtained(absent ? null : e.marksObtained());
            m.setRemarks(e.remarks());
            m.setEnteredBy(currentUser(caller));
            m.setEnteredAt(LocalDateTime.now());
            applyGrade(m, es);
            if (absent) {
                examParticipationRepository.findByExamSubject_IdAndStudent_Id(es.getId(), student.getId())
                        .ifPresent(p -> { p.setStatus(ExamParticipationStatus.ABSENT); examParticipationRepository.save(p); });
            } else {
                examParticipationRepository.findByExamSubject_IdAndStudent_Id(es.getId(), student.getId())
                        .ifPresent(p -> { p.setStatus(ExamParticipationStatus.PRESENT); examParticipationRepository.save(p); });
            }
            studentMarkRepository.save(m);
        }
        return studentMarkRepository.findByExamSubject_Id(es.getId()).stream().map(this::toResponse).toList();
    }

    @Transactional
    public StudentMarkResponse updateMark(Long id, MarkEntryRequest r, UserPrincipal caller) {
        StudentMark m = findEntity(id);
        ExamSubject es = m.getExamSubject();
        accessService.assertCanEnterMarks(caller, es);
        assertNotPublished(es.getExamination());
        validateEntry(es, r);
        boolean absent = Boolean.TRUE.equals(r.isAbsent());
        m.setIsAbsent(absent);
        m.setMarksObtained(absent ? null : r.marksObtained());
        m.setRemarks(r.remarks());
        m.setEnteredBy(currentUser(caller));
        m.setEnteredAt(LocalDateTime.now());
        applyGrade(m, es);
        return toResponse(studentMarkRepository.save(m));
    }

    @Transactional(readOnly = true)
    public List<StudentMarkResponse> byExamSubject(Long examSubjectId) {
        return studentMarkRepository.findByExamSubject_Id(examSubjectId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<StudentMarkResponse> byStudent(Long studentId, UserPrincipal caller, Pageable pageable) {
        Student student = findStudent(studentId);
        accessService.assertCanReadStudentResult(caller, student);
        var page = studentMarkRepository.findByStudent_Id(studentId, pageable);
        if (accessService.isStudent(caller)) {
            var visible = page.getContent().stream().filter(m -> m.getPublishedAt() != null).toList();
            return new org.springframework.data.domain.PageImpl<>(visible.stream().map(this::toResponse).toList(),
                    pageable, page.getTotalElements());
        }
        return page.map(this::toResponse);
    }

    /* used by ResultService */
    public List<StudentMark> findForExam(Long examId) {
        return studentMarkRepository.findByExamSubject_Examination_Id(examId);
    }

    private void validateEntry(ExamSubject es, MarkEntryRequest e) {
        boolean absent = Boolean.TRUE.equals(e.isAbsent());
        if (absent && e.marksObtained() != null) throw new IllegalArgumentException("Absent student cannot have marks");
        if (!absent && e.marksObtained() == null) throw new IllegalArgumentException("Marks are required for present students");
        if (!absent && e.marksObtained().compareTo(es.getMaxMarks()) > 0) {
            throw new IllegalArgumentException("Marks exceed maximum " + es.getMaxMarks());
        }
        if (!absent && e.marksObtained().compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("Marks cannot be negative");
    }

    private void validateParticipation(ExamSubject es, Student student) {
        if (student.getSection() == null || es.getExamination().getSection() == null
                || !student.getSection().getId().equals(es.getExamination().getSection().getId())) {
            throw new IllegalArgumentException("Student does not belong to the exam section");
        }
        if (examParticipationRepository.existsByExamSubject_IdAndStudent_Id(es.getId(), student.getId())) return;
        throw new IllegalArgumentException("Student is not on the exam roster");
    }

    private void applyGrade(StudentMark m, ExamSubject es) {
        Long yearId = es.getExamination().getAcademicYear().getId();
        if (Boolean.TRUE.equals(m.getIsAbsent())) {
            m.setGrade(null);
            m.setPassed(false);
            return;
        }
        BigDecimal percentage = gradeService.percentage(m.getMarksObtained(), es.getMaxMarks());
        m.setGrade(gradeService.gradeFor(yearId, percentage));
        m.setPassed(gradeService.isPassingGrade(yearId, m.getGrade()));
    }

    private void assertNotPublished(Examination e) {
        if (e.getStatus() == ExamStatus.PUBLISHED) throw new IllegalArgumentException("Results already published");
    }

    private ExamSubject findExamSubject(Long id) {
        return examSubjectRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exam subject with id " + id + " was not found"));
    }

    private StudentMark findEntity(Long id) {
        return studentMarkRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mark with id " + id + " was not found"));
    }

    private Student findStudent(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student with id " + id + " was not found"));
    }

    private User currentUser(UserPrincipal caller) {
        if (caller == null || caller.getId() == null) return null;
        return userRepository.findById(caller.getId()).orElse(null);
    }

    private StudentMarkResponse toResponse(StudentMark m) {
        ExamSubject es = m.getExamSubject();
        Examination e = es.getExamination();
        Student s = m.getStudent();
        String name = s.getFirstName() == null ? s.getLastName()
                : s.getLastName() == null ? s.getFirstName() : s.getFirstName() + " " + s.getLastName();
        return new StudentMarkResponse(m.getId(), es.getId(), e.getId(), e.getName(), es.getSubject().getId(),
                es.getSubject().getSubjectName(), s.getId(), name, s.getAdmissionNumber(),
                m.getMarksObtained(), es.getMaxMarks(), es.getPassMarks(), Boolean.TRUE.equals(m.getIsAbsent()),
                m.getGrade(), Boolean.TRUE.equals(m.getPassed()), m.getRemarks(), m.getEnteredAt(),
                m.getPublishedAt(), m.getVersion());
    }
}
