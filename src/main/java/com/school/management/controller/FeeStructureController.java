package com.school.management.controller;

import com.school.management.dto.FeeStructureRequest;
import com.school.management.dto.FeeStructureResponse;
import com.school.management.service.FeeStructureService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Fee structure CRUD. ADMIN only. */
@RestController
@RequestMapping("/api/fee-structures")
@PreAuthorize("hasRole('ADMIN')")
public class FeeStructureController {

    private final FeeStructureService feeStructureService;

    public FeeStructureController(FeeStructureService feeStructureService) {
        this.feeStructureService = feeStructureService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FeeStructureResponse create(@Valid @RequestBody FeeStructureRequest request) {
        return feeStructureService.create(request);
    }

    @GetMapping
    public Page<FeeStructureResponse> list(@RequestParam(required = false) Boolean active,
                                           @PageableDefault(size = 20) Pageable pageable) {
        return feeStructureService.findAll(active, pageable);
    }

    @GetMapping("/{id}")
    public FeeStructureResponse getById(@PathVariable Long id) {
        return feeStructureService.findById(id);
    }

    @GetMapping("/class/{classId}")
    public List<FeeStructureResponse> byClass(@PathVariable Long classId, @RequestParam(required = false) Boolean active) {
        return feeStructureService.byClass(classId, active);
    }

    @PutMapping("/{id}")
    public FeeStructureResponse update(@PathVariable Long id, @Valid @RequestBody FeeStructureRequest request) {
        return feeStructureService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        feeStructureService.delete(id);
    }
}
