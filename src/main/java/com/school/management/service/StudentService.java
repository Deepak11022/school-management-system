package com.school.management.service;

import com.school.management.dto.StudentRequest;
import com.school.management.dto.StudentResponse;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.entity.User;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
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
    private final StudentAccessService studentAccessService;

    public StudentService(StudentRepository studentRepository,
                          SectionRepository sectionRepository,
                          UserRepository userRepository,
                          StudentAccessService studentAccessService) {
        this.studentRepository = studentRepository;
        this.sectionRepository = sectionRepository;
        this.userRepository = userRepository;
        this.studentAccessService = studentAccessService;
    }

    /**
     * GET all students (or only those in one section when sectionId is given),
     * restricted by data-ownership rules (Phase 3 / IDOR):
     * - ADMIN/TEACHER(permitted): as permitted
     * - STUDENT: only their own record
     */
    @Transactional(readOnly = true)
    public List<StudentResponse> findAll(Long sectionId, UserPrincipal caller) {
        if (sectionId != null && !sectionRepository.existsById(sectionId)) {
            throw new ResourceNotFoundException("Section with id " + sectionId + " was not found");
        }

        List<Student> raw;
        if (studentAccessService.isStudentOnly(caller)) {
            // Student can only ever see their own record - never load/return others.
            raw = studentRepository.findByUser_Id(caller.getId())
                    .map(java.util.List::of)
                    .orElseGet(java.util.List::of);
            if (sectionId != null) {
                raw = raw.stream()
                        .filter(s -> s.getSection() != null && sectionId.equals(s.getSection().getId()))
                        .toList();
            }
        } else if (sectionId == null) {
            raw = studentRepository.findAll(Sort.by(Sort.Direction.ASC, "firstName", "lastName"));
        } else {
            raw = studentRepository.findBySection_IdOrderByFirstNameAscLastNameAsc(sectionId);
        }

        return raw.stream()
                .filter(s -> studentAccessService.canReadStudent(caller, s))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentResponse findById(Long id, UserPrincipal caller) {
        Student student = findEntity(id);
        studentAccessService.assertCanReadStudent(caller, student); // prevent IDOR
        return toResponse(student);
    }

    /**
     * Phase 4: students belonging to a teacher's assigned sections.
     * Ownership of teacherId enforced at controller; output additionally
     * filtered by {@link StudentAccessService#canReadStudent}.
     */
    @Transactional(readOnly = true)
    public List<StudentResponse> findAssignedStudents(Long teacherId, UserPrincipal caller) {
        var teacherOpt = studentAccessService.findTeacher(teacherId);
        if (teacherOpt.isEmpty()) {
            throw new com.school.management.exception.ResourceNotFoundException(
                    "Teacher with id " + teacherId + " was not found");
        }
        java.util.Set<Long> sectionIds = teacherOpt.get().getSections().stream()
                .map(Section::getId).collect(java.util.stream.Collectors.toSet());

        return studentRepository.findAll().stream()
                .filter(s -> s.getSection() != null && sectionIds.contains(s.getSection().getId()))
                .filter(s -> studentAccessService.canReadStudent(caller, s))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public StudentResponse create(StudentRequest request) {
        String admissionNumber = request.admissionNumber().trim();

        if (studentRepository.existsByAdmissionNumber(admissionNumber)) {
            throw new DuplicateResourceException(
                    "Student with admission number '" + admissionNumber + "' already exists");
        }

        Student student = new Student();
        applyRequest(student, request, admissionNumber);

        return toResponse(studentRepository.save(student));
    }

    @Transactional
    public StudentResponse update(Long id, StudentRequest request) {
        Student existing = findEntity(id);
        String admissionNumber = request.admissionNumber().trim();

        boolean admissionNumberTaken = studentRepository.findByAdmissionNumber(admissionNumber)
                .filter(other -> !other.getId().equals(id))
                .isPresent();
        if (admissionNumberTaken) {
            throw new DuplicateResourceException(
                    "Student with admission number '" + admissionNumber + "' already exists");
        }

        applyRequest(existing, request, admissionNumber);

        return toResponse(studentRepository.save(existing));
    }

    @Transactional
    public void delete(Long id) {
        studentRepository.delete(findEntity(id));
    }

    private Student findEntity(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student with id " + id + " was not found"));
    }

    /**
     * Copies request fields onto the entity. Called inside a transaction so
     * lazy section/user references can be replaced safely.
     */
    private void applyRequest(Student student, StudentRequest request, String admissionNumber) {
        student.setAdmissionNumber(admissionNumber);
        student.setFirstName(request.firstName().trim());
        student.setLastName(normalizeOptional(request.lastName()));
        student.setDateOfBirth(request.dateOfBirth());
        student.setGender(normalizeOptional(request.gender()));
        student.setAdmissionDate(request.admissionDate());
        student.setPhone(normalizeOptional(request.phone()));
        student.setAddress(normalizeOptional(request.address()));
        student.setSection(resolveSection(request.sectionId()));
        student.setGuardianName(normalizeOptional(request.guardianName()));
        student.setGuardianPhone(normalizeOptional(request.guardianPhone()));
        student.setUser(resolveUser(student, request.userId()));
    }

    private Section resolveSection(Long sectionId) {
        if (sectionId == null) {
            return null;
        }
        return sectionRepository.findById(sectionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Section with id " + sectionId + " was not found"));
    }

    /**
     * Resolves the optional login account. A user can be linked to at most
     * one student, mirroring the one-to-one mapping on the entity.
     */
    private User resolveUser(Student student, Long userId) {
        if (userId == null) {
            return null;
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User with id " + userId + " was not found"));

        Long currentStudentId = student.getId();
        boolean linkedElsewhere = studentRepository.findByUser_Id(userId)
                .filter(other -> currentStudentId == null || !other.getId().equals(currentStudentId))
                .isPresent();
        if (linkedElsewhere) {
            throw new DuplicateResourceException(
                    "User with id " + userId + " is already linked to another student");
        }

        return user;
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private StudentResponse toResponse(Student student) {
        Long sectionId = null;
        String sectionName = null;
        if (student.getSection() != null) {
            sectionId = student.getSection().getId();
            sectionName = student.getSection().getSectionName();
        }

        Long userId = null;
        if (student.getUser() != null) {
            userId = student.getUser().getId();
        }

        return new StudentResponse(
                student.getId(),
                student.getAdmissionNumber(),
                student.getFirstName(),
                student.getLastName(),
                student.getDateOfBirth(),
                student.getGender(),
                student.getAdmissionDate(),
                student.getPhone(),
                student.getAddress(),
                sectionId,
                sectionName,
                userId,
                student.getGuardianName(),
                student.getGuardianPhone(),
                student.getCreatedAt()
        );
    }
}
