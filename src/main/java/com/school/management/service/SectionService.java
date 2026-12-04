package com.school.management.service;

import com.school.management.dto.SectionRequest;
import com.school.management.dto.SectionResponse;
import com.school.management.entity.SchoolClass;
import com.school.management.entity.Section;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceInUseException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.SchoolClassRepository;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.TeacherRepository;
import com.school.management.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class SectionService {

    private final SectionRepository sectionRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;

    public SectionService(SectionRepository sectionRepository,
                          SchoolClassRepository schoolClassRepository,
                          StudentRepository studentRepository,
                          TeacherRepository teacherRepository) {
        this.sectionRepository = sectionRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
    }

    @Transactional(readOnly = true)
    public List<SectionResponse> findAll(Long classId, UserPrincipal caller) {
        List<Section> sections;

        if (classId == null) {
            sections = sectionRepository.findAllByOrderBySchoolClass_IdAscSectionNameAsc();
        } else {
            if (!schoolClassRepository.existsById(classId)) {
                throw new ResourceNotFoundException("Class with id " + classId + " was not found");
            }
            sections = sectionRepository.findBySchoolClass_IdOrderBySectionNameAsc(classId);
        }

        // Phase 4 (final verification): teachers see ONLY their assigned sections.
        java.util.stream.Stream<Section> stream = sections.stream();
        if (caller != null && "TEACHER".equals(caller.getRoleName())) {
            var teacherOpt = teacherRepository.findByUser_Id(caller.getId());
            java.util.Set<Long> assigned = teacherOpt
                    .filter(t -> Boolean.TRUE.equals(t.getActive()))
                    .map(t -> t.getSections().stream().map(Section::getId)
                            .collect(java.util.stream.Collectors.toSet()))
                    .orElse(java.util.Set.of());
            stream = stream.filter(s -> assigned.contains(s.getId()));
        }
        return stream.map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SectionResponse findById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public SectionResponse create(SectionRequest request) {
        SchoolClass schoolClass = findClass(request.classId());
        String sectionName = normalizeSectionName(request.sectionName());

        if (sectionRepository.existsBySchoolClass_IdAndSectionName(request.classId(), sectionName)) {
            throw new DuplicateResourceException(
                    "Section '" + sectionName + "' already exists in class '"
                            + schoolClass.getClassName() + "'");
        }

        Section section = new Section();
        section.setSectionName(sectionName);
        section.setSchoolClass(schoolClass);

        return toResponse(sectionRepository.save(section));
    }

    @Transactional
    public SectionResponse update(Long id, SectionRequest request) {
        Section existing = findEntity(id);
        SchoolClass schoolClass = findClass(request.classId());
        String sectionName = normalizeSectionName(request.sectionName());

        if (sectionRepository.existsBySchoolClass_IdAndSectionNameAndIdNot(
                request.classId(), sectionName, id)) {
            throw new DuplicateResourceException(
                    "Section '" + sectionName + "' already exists in class '"
                            + schoolClass.getClassName() + "'");
        }

        existing.setSectionName(sectionName);
        existing.setSchoolClass(schoolClass);

        return toResponse(sectionRepository.save(existing));
    }

    @Transactional
    public void delete(Long id) {
        Section existing = findEntity(id);

        if (studentRepository.existsBySection_Id(id)) {
            throw new ResourceInUseException(
                    "Cannot delete section '" + existing.getSectionName()
                            + "' because students are assigned to it. Move those students first.");
        }

        sectionRepository.delete(existing);
    }

    private Section findEntity(Long id) {
        return sectionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Section with id " + id + " was not found"));
    }

    private SchoolClass findClass(Long classId) {
        return schoolClassRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Class with id " + classId + " was not found"));
    }

    private String normalizeSectionName(String sectionName) {
        return sectionName.trim().toUpperCase(Locale.ROOT);
    }

    private SectionResponse toResponse(Section section) {
        return new SectionResponse(
                section.getId(),
                section.getSectionName(),
                section.getSchoolClass().getId(),
                section.getSchoolClass().getClassName()
        );
    }
}
