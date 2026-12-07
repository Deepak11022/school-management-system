package com.school.management.service;

import com.school.management.dto.AcademicYearRequest;
import com.school.management.dto.AcademicYearResponse;
import com.school.management.entity.AcademicYear;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceInUseException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.AcademicYearRepository;
import com.school.management.repository.ExaminationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AcademicYearService {

    private final AcademicYearRepository academicYearRepository;
    private final ExaminationRepository examinationRepository;

    public AcademicYearService(AcademicYearRepository academicYearRepository, ExaminationRepository examinationRepository) {
        this.academicYearRepository = academicYearRepository;
        this.examinationRepository = examinationRepository;
    }

    @Transactional
    public AcademicYearResponse create(AcademicYearRequest r) {
        validateRange(r);
        if (academicYearRepository.existsByLabel(r.label().trim())) {
            throw new DuplicateResourceException("Academic year '" + r.label() + "' already exists");
        }
        AcademicYear y = new AcademicYear();
        y.setLabel(r.label().trim());
        y.setStartDate(r.startDate());
        y.setEndDate(r.endDate());
        y.setActive(r.active() == null || r.active());
        return toResponse(academicYearRepository.save(y));
    }

    @Transactional(readOnly = true)
    public List<AcademicYearResponse> findAll(Boolean active) {
        return (active == null ? academicYearRepository.findAll() : academicYearRepository.findByActiveOrderByStartDateDesc(active))
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AcademicYearResponse findById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public AcademicYearResponse update(Long id, AcademicYearRequest r) {
        validateRange(r);
        AcademicYear y = findEntity(id);
        if (academicYearRepository.findByLabel(r.label().trim())
                .filter(other -> !other.getId().equals(id)).isPresent()) {
            throw new DuplicateResourceException("Academic year '" + r.label() + "' already exists");
        }
        y.setLabel(r.label().trim());
        y.setStartDate(r.startDate());
        y.setEndDate(r.endDate());
        y.setActive(r.active() == null || r.active());
        return toResponse(academicYearRepository.save(y));
    }

    @Transactional
    public void delete(Long id) {
        AcademicYear y = findEntity(id);
        if (!examinationRepository.findByAcademicYear_Id(id).isEmpty()) {
            throw new ResourceInUseException("Cannot delete academic year with examinations");
        }
        academicYearRepository.delete(y);
    }

    public AcademicYear findEntity(Long id) {
        return academicYearRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year with id " + id + " was not found"));
    }

    private void validateRange(AcademicYearRequest r) {
        if (r.endDate() == null || r.startDate() == null || !r.endDate().isAfter(r.startDate())) {
            throw new IllegalArgumentException("End date must be after start date");
        }
    }

    private AcademicYearResponse toResponse(AcademicYear y) {
        return new AcademicYearResponse(y.getId(), y.getLabel(), y.getStartDate(), y.getEndDate(), Boolean.TRUE.equals(y.getActive()));
    }
}
