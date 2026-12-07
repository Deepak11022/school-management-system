package com.school.management.service;

import com.school.management.dto.StudentRequest;
import com.school.management.dto.StudentResponse;
import com.school.management.entity.AcademicYear;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.entity.User;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.AcademicYearRepository;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.UserRepository;
import com.school.management.security.UserPrincipal;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final SectionRepository sectionRepository;
    private final UserRepository userRepository;
    private final AcademicYearRepository academicYearRepository;
    private final StudentAccessService studentAccessService;

    public StudentService(StudentRepository studentRepository,
                          SectionRepository sectionRepository,
                          UserRepository userRepository,
                          AcademicYearRepository academicYearRepository,
                          StudentAccessService studentAccessService) {
        this.studentRepository = studentRepository;
        this.sectionRepository = sectionRepository;
        this.userRepository = userRepository;
        this.academicYearRepository = academicYearRepository;
        this.studentAccessService = studentAccessService;
    }

    @Transactional
    public StudentResponse create(StudentRequest request) {
        validateForCreate(request);
        ensureAdmissionNumberUnique(request.admissionNumber(), null);
        ensureRollNumberUnique(request.rollNumber(), request.academicYearId(), null);
        ensureEmailUnique(request.email(), null);

        Student student = new Student();
        applyRequest(student, request);
        return toResponse(studentRepository.save(student));
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> findAll(UserPrincipal principal, Long sectionId, Long classId, Long academicYearId, String q) {
        if (sectionId != null) studentAccessService.requireCanAccessSection(principal, sectionId);
        List<Student> students;
        if (sectionId != null && academicYearId != null) {
            students = studentRepository.findBySection_IdAndAcademicYear_IdOrderByFirstNameAscLastNameAsc(sectionId, academicYearId);
        } else if (sectionId != null) {
            students = studentRepository.findBySection_IdOrderByFirstNameAscLastNameAsc(sectionId);
        } else if (classId != null) {
            students = studentRepository.findBySection_SchoolClass_IdOrderByFirstNameAscLastNameAsc(classId);
        } else if (academicYearId != null) {
            students = studentRepository.findByAcademicYear_IdOrderByFirstNameAscLastNameAsc(academicYearId);
        } else {
            students = studentRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
        }

        String needle = q == null ? "" : q.trim().toLowerCase();
        return students.stream()
                .filter(studentAccessService.canAccessStudent(principal))
                .filter(s -> {
                    if (needle.isEmpty()) return true;
                    String hay = String.join(" ",
                            safe(s.getFirstName()), safe(s.getLastName()), safe(s.getAdmissionNumber()),
                            safe(s.getRollNumber()), safe(s.getFatherName()), safe(s.getMotherName()),
                            safe(s.getEmail()), safe(s.getGuardianName()), safe(s.getPhone()));
                    return hay.toLowerCase().contains(needle);
                })
                .map(this::toResponse)
                .toList();
    }

    /** Students visible to the caller that belong to sections assigned to the given teacher. */
    @Transactional(readOnly = true)
    public List<StudentResponse> findAssignedStudents(Long teacherId, UserPrincipal principal) {
        var teacherOpt = studentAccessService.findTeacher(teacherId);
        if (teacherOpt.isEmpty()) return List.of();
        var teacher = teacherOpt.get();
        var sectionIds = teacher.getSections().stream().map(Section::getId).toList();
        if (sectionIds.isEmpty()) return List.of();
        return sectionIds.stream()
                .flatMap(sid -> studentRepository.findBySection_IdOrderByFirstNameAscLastNameAsc(sid).stream())
                .filter(studentAccessService.canAccessStudent(principal))
                .distinct()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentResponse findById(UserPrincipal principal, Long id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        studentAccessService.requireCanAccessStudent(principal, student);
        return toResponse(student);
    }

    @Transactional
    public StudentResponse update(Long id, StudentRequest request) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));

        if (!student.getAdmissionNumber().equals(request.admissionNumber())) {
            ensureAdmissionNumberUnique(request.admissionNumber(), id);
        }
        ensureRollNumberUnique(request.rollNumber(), request.academicYearId(), id);
        ensureEmailUnique(request.email(), id);

        applyRequest(student, request);
        return toResponse(studentRepository.save(student));
    }

    @Transactional
    public void delete(Long id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        // Safe deactivation alternative is not modeled in schema yet; keep existing delete behavior.
        // Attendance FK references students, so delete may fail when history exists; caller gets DB error.
        // (Do not destroy attendance history silently.)
        studentRepository.delete(student);
    }

    private void validateForCreate(StudentRequest request) {
        if (isBlank(request.rollNumber())) throw new DuplicateResourceException("Roll number is required");
        if (isBlank(request.fatherName())) throw new DuplicateResourceException("Father name is required");
        if (request.academicYearId() == null) throw new DuplicateResourceException("Academic year is required");
    }

    private void ensureAdmissionNumberUnique(String admissionNumber, Long currentId) {
        boolean exists = currentId == null
                ? studentRepository.existsByAdmissionNumber(admissionNumber)
                : studentRepository.existsByAdmissionNumberAndIdNot(admissionNumber, currentId);
        if (exists) {
            throw new DuplicateResourceException("Admission number already exists: " + admissionNumber);
        }
    }

    private void ensureRollNumberUnique(String rollNumber, Long academicYearId, Long currentId) {
        if (isBlank(rollNumber)) return; // optional for legacy updates unless create validation requires it
        boolean exists;
        if (academicYearId != null) {
            exists = currentId == null
                    ? studentRepository.existsByRollNumberAndAcademicYear_Id(rollNumber, academicYearId)
                    : studentRepository.existsByRollNumberAndAcademicYear_IdAndIdNot(rollNumber, academicYearId, currentId);
        } else {
            exists = currentId == null
                    ? studentRepository.existsByRollNumberAndAcademicYearIsNull(rollNumber)
                    : studentRepository.existsByRollNumberAndAcademicYearIsNullAndIdNot(rollNumber, currentId);
        }
        if (exists) {
            throw new DuplicateResourceException("Roll number already exists for the selected academic year: " + rollNumber);
        }
    }

    private void ensureEmailUnique(String email, Long currentId) {
        if (isBlank(email)) return;
        boolean exists = currentId == null
                ? studentRepository.existsByEmailIgnoreCase(email)
                : studentRepository.existsByEmailIgnoreCaseAndIdNot(email, currentId);
        if (exists) {
            throw new DuplicateResourceException("Student email already exists: " + email);
        }
    }

    private void applyRequest(Student student, StudentRequest request) {
        student.setAdmissionNumber(request.admissionNumber());
        student.setRollNumber(trimToNull(request.rollNumber()));
        student.setFirstName(request.firstName());
        student.setLastName(request.lastName());
        student.setDateOfBirth(request.dateOfBirth());
        student.setGender(request.gender());
        student.setFatherName(trimToNull(request.fatherName()));
        student.setMotherName(trimToNull(request.motherName()));
        student.setAdmissionDate(request.admissionDate());
        student.setPhone(request.phone());
        student.setEmail(trimToNull(request.email()));
        student.setAddress(request.address());
        student.setSection(resolveSection(request.sectionId()));
        student.setAcademicYear(resolveAcademicYear(request.academicYearId()));
        student.setGuardianName(request.guardianName());
        student.setGuardianPhone(request.guardianPhone());
        student.setUser(resolveUser(request.userId()));
    }

    private Section resolveSection(Long sectionId) {
        if (sectionId == null) return null;
        return sectionRepository.findById(sectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Section not found with id: " + sectionId));
    }

    private AcademicYear resolveAcademicYear(Long academicYearId) {
        if (academicYearId == null) return null;
        return academicYearRepository.findById(academicYearId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found with id: " + academicYearId));
    }

    private User resolveUser(Long userId) {
        if (userId == null) return null;
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
    }

    private StudentResponse toResponse(Student student) {
        Section section = student.getSection();
        AcademicYear ay = student.getAcademicYear();
        User user = student.getUser();
        return new StudentResponse(
                student.getId(),
                student.getAdmissionNumber(),
                student.getRollNumber(),
                student.getFirstName(),
                student.getLastName(),
                student.getDateOfBirth(),
                student.getGender(),
                student.getFatherName(),
                student.getMotherName(),
                student.getAdmissionDate(),
                student.getPhone(),
                student.getEmail(),
                student.getAddress(),
                section == null ? null : section.getId(),
                section == null ? null : section.getSectionName(),
                ay == null ? null : ay.getId(),
                ay == null ? null : ay.getLabel(),
                user == null ? null : user.getId(),
                student.getGuardianName(),
                student.getGuardianPhone(),
                student.getCreatedAt()
        );
    }

    private static boolean isBlank(String v) { return v == null || v.trim().isEmpty(); }
    private static String trimToNull(String v) { return isBlank(v) ? null : v.trim(); }
    private static String safe(String v) { return v == null ? "" : v; }
}

