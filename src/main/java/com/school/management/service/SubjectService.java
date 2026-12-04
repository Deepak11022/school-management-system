package com.school.management.service;

import com.school.management.dto.SubjectRequest;
import com.school.management.dto.SubjectResponse;
import com.school.management.entity.Subject;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.SubjectRepository;
import com.school.management.repository.TeacherRepository;
import com.school.management.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final TeacherRepository teacherRepository;

    public SubjectService(SubjectRepository subjectRepository, TeacherRepository teacherRepository) {
        this.subjectRepository = subjectRepository;
        this.teacherRepository = teacherRepository;
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> findAll(UserPrincipal caller) {
        java.util.stream.Stream<Subject> stream = subjectRepository.findAllByOrderBySubjectNameAsc().stream();
        // Phase 4 (final verification): teachers see ONLY their assigned subjects.
        if (caller != null && "TEACHER".equals(caller.getRoleName())) {
            var teacherOpt = teacherRepository.findByUser_Id(caller.getId());
            java.util.Set<Long> assigned = teacherOpt
                    .filter(t -> Boolean.TRUE.equals(t.getActive()))
                    .map(t -> t.getSubjects().stream().map(Subject::getId)
                            .collect(java.util.stream.Collectors.toSet()))
                    .orElse(java.util.Set.of());
            stream = stream.filter(s -> assigned.contains(s.getId()));
        }
        return stream.map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SubjectResponse findById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public SubjectResponse create(SubjectRequest request) {
        String subjectName = request.subjectName().trim();
        String subjectCode = normalizeCode(request.subjectCode());

        if (subjectRepository.existsBySubjectName(subjectName)) {
            throw new DuplicateResourceException("Subject '" + subjectName + "' already exists");
        }

        if (subjectCode != null && subjectRepository.existsBySubjectCode(subjectCode)) {
            throw new DuplicateResourceException("Subject code '" + subjectCode + "' already exists");
        }

        Subject saved = subjectRepository.save(new Subject(subjectName, subjectCode));
        return toResponse(saved);
    }

    @Transactional
    public SubjectResponse update(Long id, SubjectRequest request) {
        Subject existing = findEntity(id);
        String subjectName = request.subjectName().trim();
        String subjectCode = normalizeCode(request.subjectCode());

        if (subjectRepository.existsBySubjectNameAndIdNot(subjectName, id)) {
            throw new DuplicateResourceException("Subject '" + subjectName + "' already exists");
        }

        if (subjectCode != null && subjectRepository.existsBySubjectCodeAndIdNot(subjectCode, id)) {
            throw new DuplicateResourceException("Subject code '" + subjectCode + "' already exists");
        }

        existing.setSubjectName(subjectName);
        existing.setSubjectCode(subjectCode);

        return toResponse(subjectRepository.save(existing));
    }

    @Transactional
    public void delete(Long id) {
        subjectRepository.delete(findEntity(id));
    }

    private Subject findEntity(Long id) {
        return subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject with id " + id + " was not found"));
    }

    private String normalizeCode(String subjectCode) {
        if (subjectCode == null || subjectCode.isBlank()) {
            return null;
        }
        return subjectCode.trim().toUpperCase(Locale.ROOT);
    }

    private SubjectResponse toResponse(Subject subject) {
        return new SubjectResponse(subject.getId(), subject.getSubjectName(), subject.getSubjectCode());
    }
}
