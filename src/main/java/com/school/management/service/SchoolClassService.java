package com.school.management.service;

import com.school.management.dto.SchoolClassRequest;
import com.school.management.dto.SchoolClassResponse;
import com.school.management.entity.SchoolClass;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceInUseException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.SchoolClassRepository;
import com.school.management.repository.SectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SchoolClassService {

    private final SchoolClassRepository schoolClassRepository;
    private final SectionRepository sectionRepository;

    public SchoolClassService(SchoolClassRepository schoolClassRepository,
                              SectionRepository sectionRepository) {
        this.schoolClassRepository = schoolClassRepository;
        this.sectionRepository = sectionRepository;
    }

    @Transactional(readOnly = true)
    public List<SchoolClassResponse> findAll() {
        return schoolClassRepository.findAllByOrderByIdAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SchoolClassResponse findById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public SchoolClassResponse create(SchoolClassRequest request) {
        String className = request.className().trim();

        if (schoolClassRepository.existsByClassName(className)) {
            throw new DuplicateResourceException("Class '" + className + "' already exists");
        }

        SchoolClass saved = schoolClassRepository.save(new SchoolClass(className));
        return toResponse(saved);
    }

    @Transactional
    public SchoolClassResponse update(Long id, SchoolClassRequest request) {
        SchoolClass existing = findEntity(id);
        String className = request.className().trim();

        if (schoolClassRepository.existsByClassNameAndIdNot(className, id)) {
            throw new DuplicateResourceException("Class '" + className + "' already exists");
        }

        existing.setClassName(className);
        return toResponse(schoolClassRepository.save(existing));
    }

    @Transactional
    public void delete(Long id) {
        SchoolClass existing = findEntity(id);

        if (sectionRepository.existsBySchoolClass_Id(id)) {
            throw new ResourceInUseException(
                    "Cannot delete class '" + existing.getClassName()
                            + "' because it still has sections. Delete or move those sections first.");
        }

        schoolClassRepository.delete(existing);
    }

    private SchoolClass findEntity(Long id) {
        return schoolClassRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Class with id " + id + " was not found"));
    }

    private SchoolClassResponse toResponse(SchoolClass schoolClass) {
        return new SchoolClassResponse(schoolClass.getId(), schoolClass.getClassName());
    }
}
