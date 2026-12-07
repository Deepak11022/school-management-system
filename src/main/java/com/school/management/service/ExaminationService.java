package com.school.management.service;

import com.school.management.dto.AcademicYearResponse;
import com.school.management.dto.ExamParticipationResponse;
import com.school.management.dto.ExamSubjectRequest;
import com.school.management.dto.ExamSubjectResponse;
import com.school.management.dto.ExaminationRequest;
import com.school.management.dto.ExaminationResponse;
import com.school.management.entity.ExamParticipation;
import com.school.management.entity.ExamParticipationStatus;
import com.school.management.entity.ExamSubject;
import com.school.management.entity.ExamStatus;
import com.school.management.entity.Examination;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.entity.Subject;
import com.school.management.entity.User;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceInUseException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.AcademicYearRepository;
import com.school.management.repository.ExamParticipationRepository;
import com.school.management.repository.ExamSubjectRepository;
import com.school.management.repository.ExaminationRepository;
import com.school.management.repository.SchoolClassRepository;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentMarkRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.SubjectRepository;
import com.school.management.repository.UserRepository;
import com.school.management.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ExaminationService {

    private final ExaminationRepository examinationRepository;
    private final ExamSubjectRepository examSubjectRepository;
    private final ExamParticipationRepository examParticipationRepository;
    private final StudentMarkRepository studentMarkRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final SectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;

    public ExaminationService(ExaminationRepository examinationRepository, ExamSubjectRepository examSubjectRepository,
                              ExamParticipationRepository examParticipationRepository, StudentMarkRepository studentMarkRepository,
                              AcademicYearRepository academicYearRepository, SchoolClassRepository schoolClassRepository,
                              SectionRepository sectionRepository, SubjectRepository subjectRepository,
                              StudentRepository studentRepository, UserRepository userRepository) {
        this.examinationRepository = examinationRepository;
        this.examSubjectRepository = examSubjectRepository;
        this.examParticipationRepository = examParticipationRepository;
        this.studentMarkRepository = studentMarkRepository;
        this.academicYearRepository = academicYearRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.sectionRepository = sectionRepository;
        this.subjectRepository = subjectRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ExaminationResponse create(ExaminationRequest r, UserPrincipal caller) {
        String code = r.code().trim().toUpperCase();
        if (examinationRepository.existsByCode(code)) throw new DuplicateResourceException("Exam code '" + code + "' already exists");
        Examination e = new Examination();
        apply(e, r, code);
        e.setCreatedBy(currentUser(caller));
        return toResponse(examinationRepository.save(e));
    }

    @Transactional(readOnly = true)
    public Page<ExaminationResponse> findAll(ExamStatus status, Pageable pageable) {
        return (status == null ? examinationRepository.findAll(pageable) : examinationRepository.findByStatus(status, pageable))
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ExaminationResponse findById(Long id) { return toResponse(findEntity(id)); }

    @Transactional(readOnly = true)
    public List<ExaminationResponse> byYear(Long academicYearId) {
        return examinationRepository.findByAcademicYear_Id(academicYearId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ExaminationResponse> byClassAndYear(Long classId, Long academicYearId) {
        return examinationRepository.findBySchoolClass_IdAndAcademicYear_Id(classId, academicYearId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public ExaminationResponse update(Long id, ExaminationRequest r) {
        Examination e = findEntity(id);
        assertNotPublished(e);
        String code = r.code().trim().toUpperCase();
        if (examinationRepository.existsByCodeAndIdNot(code, id)) throw new DuplicateResourceException("Exam code '" + code + "' already exists");
        apply(e, r, code);
        return toResponse(examinationRepository.save(e));
    }

    @Transactional
    public void delete(Long id) {
        Examination e = findEntity(id);
        if (!examSubjectRepository.findByExamination_Id(id).isEmpty()) {
            throw new ResourceInUseException("Cannot delete exam with scheduled subjects");
        }
        examinationRepository.delete(e);
    }

    @Transactional
    public ExaminationResponse publish(Long id) {
        Examination e = findEntity(id);
        if (examSubjectRepository.findByExamination_Id(id).isEmpty()) throw new IllegalArgumentException("Cannot publish an exam without subjects");
        e.setStatus(ExamStatus.PUBLISHED);
        e.setPublishedAt(LocalDateTime.now());
        examinationRepository.save(e);
        studentMarkRepository.findByExamSubject_Examination_Id(id).forEach(m -> {
            m.setPublishedAt(LocalDateTime.now());
            studentMarkRepository.save(m);
        });
        return toResponse(e);
    }

    // ---------- exam subjects / scheduling ----------

    @Transactional
    public ExamSubjectResponse addSubject(Long examId, ExamSubjectRequest r) {
        Examination e = findEntity(examId);
        assertNotPublished(e);
        if (examSubjectRepository.existsByExamination_IdAndSubject_Id(examId, r.subjectId())) {
            throw new DuplicateResourceException("Subject already scheduled for this exam");
        }
        validateBounds(r);
        checkOverlap(e, r, null);
        ExamSubject es = new ExamSubject();
        applySubject(es, e, r);
        return toSubjectResponse(examSubjectRepository.save(es));
    }

    @Transactional(readOnly = true)
    public List<ExamSubjectResponse> subjects(Long examId) {
        return examSubjectRepository.findByExamination_Id(examId).stream().map(this::toSubjectResponse).toList();
    }

    @Transactional
    public ExamSubjectResponse updateSubject(Long examId, Long subjectId, ExamSubjectRequest r) {
        Examination e = findEntity(examId);
        assertNotPublished(e);
        ExamSubject es = examSubjectRepository.findWithDetailsById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam subject with id " + subjectId + " was not found"));
        if (!es.getExamination().getId().equals(examId)) throw new ResourceNotFoundException("Exam subject not in this exam");
        validateBounds(r);
        checkOverlap(e, r, subjectId);
        applySubject(es, e, r);
        return toSubjectResponse(examSubjectRepository.save(es));
    }

    @Transactional
    public void removeSubject(Long examId, Long subjectId) {
        Examination e = findEntity(examId);
        assertNotPublished(e);
        ExamSubject es = examSubjectRepository.findWithDetailsById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam subject with id " + subjectId + " was not found"));
        if (!es.getExamination().getId().equals(examId)) throw new ResourceNotFoundException("Exam subject not in this exam");
        if (examParticipationRepository.findByExamSubject_Id(subjectId).isEmpty()
                && studentMarkRepository.findByExamSubject_Id(subjectId).isEmpty()) {
            examSubjectRepository.delete(es);
        } else {
            throw new ResourceInUseException("Cannot remove subject with participation or marks");
        }
    }

    // ---------- roster ----------

    @Transactional
    public List<ExamParticipationResponse> generateRoster(Long examId) {
        Examination e = findEntity(examId);
        assertNotPublished(e);
        List<Student> students = e.getSection() != null
                ? studentRepository.findBySection_IdOrderByFirstNameAscLastNameAsc(e.getSection().getId())
                : studentRepository.findBySection_SchoolClass_IdOrderByFirstNameAscLastNameAsc(e.getSchoolClass().getId());
        Set<String> existing = new HashSet<>();
        for (ExamSubject es : examSubjectRepository.findByExamination_Id(examId)) {
            examParticipationRepository.findByExamSubject_Id(es.getId())
                    .forEach(p -> existing.add(es.getId() + ":" + p.getStudent().getId()));
        }
        for (ExamSubject es : examSubjectRepository.findByExamination_Id(examId)) {
            for (Student s : students) {
                String key = es.getId() + ":" + s.getId();
                if (!existing.contains(key)) {
                    ExamParticipation p = new ExamParticipation();
                    p.setExamSubject(es);
                    p.setStudent(s);
                    p.setStatus(ExamParticipationStatus.ELIGIBLE);
                    examParticipationRepository.save(p);
                }
            }
        }
        List<ExamSubject> subjects = examSubjectRepository.findByExamination_Id(examId);
        if (subjects.isEmpty()) return List.of();
        return examParticipationRepository.findByExamSubject_Id(subjects.get(0).getId()).stream()
                .map(this::toParticipationResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ExamParticipationResponse> roster(Long examId) {
        List<ExamSubject> subjects = examSubjectRepository.findByExamination_Id(examId);
        if (subjects.isEmpty()) return List.of();
        return examParticipationRepository.findByExamSubject_Id(subjects.get(0).getId()).stream()
                .map(this::toParticipationResponse).toList();
    }

    // ---------- helpers ----------

    private void apply(Examination e, ExaminationRequest r, String code) {
        e.setName(r.name().trim());
        e.setCode(code);
        e.setExamType(r.examType());
        e.setAcademicYear(academicYearRepository.findById(r.academicYearId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic year with id " + r.academicYearId() + " was not found")));
        e.setSchoolClass(schoolClassRepository.findById(r.classId())
                .orElseThrow(() -> new ResourceNotFoundException("Class with id " + r.classId() + " was not found")));
        e.setSection(r.sectionId() == null ? null : sectionRepository.findById(r.sectionId())
                .orElseThrow(() -> new ResourceNotFoundException("Section with id " + r.sectionId() + " was not found")));
        e.setStatus(r.status() == null ? ExamStatus.DRAFT : r.status());
    }

    private void applySubject(ExamSubject es, Examination e, ExamSubjectRequest r) {
        es.setExamination(e);
        es.setSubject(subjectRepository.findById(r.subjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject with id " + r.subjectId() + " was not found")));
        es.setExamDate(r.examDate());
        es.setStartTime(r.startTime());
        es.setEndTime(r.endTime());
        es.setDurationMinutes(r.durationMinutes());
        es.setMaxMarks(r.maxMarks());
        es.setPassMarks(r.passMarks());
        es.setRoom(r.room());
        es.setRemarks(r.remarks());
    }

    private void validateBounds(ExamSubjectRequest r) {
        if (!r.endTime().isAfter(r.startTime())) throw new IllegalArgumentException("End time must be after start time");
        if (r.passMarks().compareTo(r.maxMarks()) > 0) throw new IllegalArgumentException("Pass marks cannot exceed maximum marks");
        if (r.maxMarks().compareTo(java.math.BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Maximum marks must be positive");
    }

    /** Overlap rule: same day + intersecting time; scoped to exams of same class/section group. */
    private void checkOverlap(Examination e, ExamSubjectRequest r, Long excludeSubjectId) {
        for (ExamSubject other : examSubjectRepository.findOverlapping(r.examDate(), r.startTime(), r.endTime(), null)) {
            if (excludeSubjectId != null && other.getId().equals(excludeSubjectId)) continue;
            Examination oe = other.getExamination();
            if (oe.getSchoolClass().getId().equals(e.getSchoolClass().getId())
                    && (e.getSection() == null || oe.getSection() == null
                        || oe.getSection().getId().equals(e.getSection().getId()))) {
                throw new DuplicateResourceException("Overlapping exam schedule with '" + oe.getName() + "'");
            }
        }
    }

    private void assertNotPublished(Examination e) {
        if (e.getStatus() == ExamStatus.PUBLISHED) throw new IllegalArgumentException("Published examinations cannot be modified");
    }

    private Examination findEntity(Long id) {
        return examinationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Examination with id " + id + " was not found"));
    }

    private User currentUser(UserPrincipal caller) {
        if (caller == null || caller.getId() == null) return null;
        return userRepository.findById(caller.getId()).orElse(null);
    }

    private ExaminationResponse toResponse(Examination e) {
        return new ExaminationResponse(e.getId(), e.getName(), e.getCode(), e.getExamType(),
                e.getAcademicYear().getId(), e.getAcademicYear().getLabel(),
                e.getSchoolClass().getId(), e.getSchoolClass().getClassName(),
                e.getSection() != null ? e.getSection().getId() : null,
                e.getSection() != null ? e.getSection().getSectionName() : null,
                e.getStatus(), e.getPublishedAt(), e.getCreatedAt(), e.getUpdatedAt(), e.getVersion());
    }

    private ExamSubjectResponse toSubjectResponse(ExamSubject es) {
        return new ExamSubjectResponse(es.getId(), es.getExamination().getId(), es.getSubject().getId(),
                es.getSubject().getSubjectName(), es.getSubject().getSubjectCode(), es.getExamDate(),
                es.getStartTime(), es.getEndTime(), es.getDurationMinutes(), es.getMaxMarks(), es.getPassMarks(),
                es.getRoom(), es.getRemarks(), es.getCreatedAt(), es.getUpdatedAt(), es.getVersion());
    }

    private ExamParticipationResponse toParticipationResponse(ExamParticipation p) {
        Student s = p.getStudent();
        String name = s.getFirstName() == null ? s.getLastName()
                : s.getLastName() == null ? s.getFirstName() : s.getFirstName() + " " + s.getLastName();
        return new ExamParticipationResponse(p.getId(), p.getExamSubject().getId(), s.getId(), name,
                s.getAdmissionNumber(), p.getStatus());
    }
}
