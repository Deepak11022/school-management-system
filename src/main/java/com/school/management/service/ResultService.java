package com.school.management.service;

import com.school.management.dto.ExaminationSummaryResponse;
import com.school.management.dto.ReportCardResponse;
import com.school.management.dto.ResultResponse;
import com.school.management.dto.StudentMarkResponse;
import com.school.management.entity.ExamSubject;
import com.school.management.entity.Examination;
import com.school.management.entity.Student;
import com.school.management.entity.StudentMark;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.ExamSubjectRepository;
import com.school.management.repository.ExaminationRepository;
import com.school.management.repository.StudentMarkRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Derived results / report cards / exam summaries. Publish rules enforced at mark level. */
@Service
public class ResultService {

    private final StudentMarkRepository studentMarkRepository;
    private final ExaminationRepository examinationRepository;
    private final ExamSubjectRepository examSubjectRepository;
    private final StudentRepository studentRepository;
    private final ExamAccessService accessService;
    private final GradeService gradeService;

    public ResultService(StudentMarkRepository studentMarkRepository, ExaminationRepository examinationRepository,
                         ExamSubjectRepository examSubjectRepository, StudentRepository studentRepository,
                         ExamAccessService accessService, GradeService gradeService) {
        this.studentMarkRepository = studentMarkRepository;
        this.examinationRepository = examinationRepository;
        this.examSubjectRepository = examSubjectRepository;
        this.studentRepository = studentRepository;
        this.accessService = accessService;
        this.gradeService = gradeService;
    }

    @Transactional(readOnly = true)
    public List<ResultResponse> forStudent(Long studentId, UserPrincipal caller) {
        Student s = findStudent(studentId);
        accessService.assertCanReadStudentResult(caller, s);
        Map<Long, List<StudentMark>> byExam = new LinkedHashMap<>();
        for (StudentMark m : studentMarkRepository.findByStudent_Id(studentId, org.springframework.data.domain.PageRequest.of(0, 10000))) {
            // STUDENT sees only published results
            if (accessService.isStudent(caller) && m.getPublishedAt() == null) continue;
            byExam.computeIfAbsent(m.getExamSubject().getExamination().getId(), k -> new ArrayList<>()).add(m);
        }
        return byExam.values().stream().map(this::toResult).toList();
    }

    @Transactional(readOnly = true)
    public List<ResultResponse> mine(UserPrincipal caller) {
        Student own = accessService.ownStudent(caller);
        if (own == null) throw new ResourceNotFoundException("No student profile linked to current user");
        return forStudent(own.getId(), caller);
    }

    @Transactional(readOnly = true)
    public List<ResultResponse> byExam(Long examId) {
        Examination exam = examinationRepository.findWithDetailsById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination with id " + examId + " was not found"));
        Map<Long, List<StudentMark>> byStudent = new LinkedHashMap<>();
        for (StudentMark m : studentMarkRepository.findByExamSubject_Examination_Id(examId)) {
            byStudent.computeIfAbsent(m.getStudent().getId(), k -> new ArrayList<>()).add(m);
        }
        return byStudent.values().stream().map(this::toResult).toList();
    }

    @Transactional(readOnly = true)
    public ReportCardResponse reportCard(Long studentId, Long academicYearId, UserPrincipal caller) {
        Student s = findStudent(studentId);
        accessService.assertCanReadStudentResult(caller, s);
        List<ResultResponse> results = forStudent(studentId, caller).stream()
                .filter(r -> academicYearId == null || academicYearId.equals(r.academicYearId()))
                .filter(ResultResponse::published)
                .toList();
        BigDecimal total = results.stream().map(ResultResponse::totalMarksObtained).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal max = results.stream().map(ResultResponse::totalMaxMarks).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pct = total.max(max).compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO : total.multiply(BigDecimal.valueOf(100)).divide(max, 2, RoundingMode.HALF_UP);
        var sec = s.getSection();
        return new ReportCardResponse(s.getId(), name(s), s.getAdmissionNumber(), academicYearId,
                null, sec != null && sec.getSchoolClass() != null ? sec.getSchoolClass().getId() : null,
                sec != null && sec.getSchoolClass() != null ? sec.getSchoolClass().getClassName() : null,
                sec != null ? sec.getSectionName() : null, total, max, pct,
                gradeService.gradeFor(academicYearId, pct), results.stream().allMatch(ResultResponse::passed), results);
    }

    @Transactional(readOnly = true)
    public ExaminationSummaryResponse summary(Long examId) {
        List<ResultResponse> results = byExam(examId);
        Examination exam = examinationRepository.findWithDetailsById(examId).orElseThrow();
        if (results.isEmpty()) return new ExaminationSummaryResponse(examId, exam.getName(), 0, BigDecimal.ZERO, 0, 0, 0, BigDecimal.ZERO);
        BigDecimal avg = results.stream().map(ResultResponse::percentage).reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(results.size()), 2, RoundingMode.HALF_UP);
        long passed = results.stream().filter(ResultResponse::passed).count();
        long absent = studentMarkRepository.findByExamSubject_Examination_Id(examId).stream()
                .filter(m -> Boolean.TRUE.equals(m.getIsAbsent())).count();
        BigDecimal passPct = BigDecimal.valueOf(passed).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(results.size()), 2, RoundingMode.HALF_UP);
        return new ExaminationSummaryResponse(examId, exam.getName(), results.size(), avg, passed,
                results.size() - passed, absent, passPct);
    }

    private ResultResponse toResult(List<StudentMark> marks) {
        Examination exam = marks.get(0).getExamSubject().getExamination();
        Student student = marks.get(0).getStudent();
        BigDecimal total = BigDecimal.ZERO, max = BigDecimal.ZERO;
        boolean allPublished = true, allPassed = true;
        for (StudentMark m : marks) {
            max = max.add(m.getExamSubject().getMaxMarks());
            if (!Boolean.TRUE.equals(m.getIsAbsent())) total = total.add(m.getMarksObtained());
            if (m.getPublishedAt() == null) allPublished = false;
            if (Boolean.TRUE.equals(m.getIsAbsent()) || !Boolean.TRUE.equals(m.getPassed())) allPassed = false;
        }
        BigDecimal pct = gradeService.percentage(total, max);
        return new ResultResponse(student.getId(), name(student), student.getAdmissionNumber(), exam.getId(), exam.getName(),
                exam.getAcademicYear().getId(), exam.getAcademicYear().getLabel(), total, max, pct,
                gradeService.gradeFor(exam.getAcademicYear().getId(), pct), allPassed, allPublished,
                marks.get(0).getPublishedAt(), marks.stream().map(this::toMarkResponse).toList());
    }

    private StudentMarkResponse toMarkResponse(StudentMark m) {
        ExamSubject es = m.getExamSubject();
        return new StudentMarkResponse(m.getId(), es.getId(), es.getExamination().getId(), es.getExamination().getName(),
                es.getSubject().getId(), es.getSubject().getSubjectName(), m.getStudent().getId(),
                name(m.getStudent()), m.getStudent().getAdmissionNumber(), m.getMarksObtained(), es.getMaxMarks(),
                es.getPassMarks(), Boolean.TRUE.equals(m.getIsAbsent()), m.getGrade(),
                Boolean.TRUE.equals(m.getPassed()), m.getRemarks(), m.getEnteredAt(), m.getPublishedAt(), m.getVersion());
    }

    private String name(Student s) {
        if (s.getFirstName() == null) return s.getLastName();
        if (s.getLastName() == null) return s.getFirstName();
        return s.getFirstName() + " " + s.getLastName();
    }

    private Student findStudent(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student with id " + id + " was not found"));
    }
}
