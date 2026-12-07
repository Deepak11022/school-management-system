package com.school.management.service;

import com.school.management.dto.CollectionReportResponse;
import com.school.management.dto.FeeSummaryResponse;
import com.school.management.dto.OverdueFeeResponse;
import com.school.management.dto.PendingFeeResponse;
import com.school.management.entity.FeeAssignment;
import com.school.management.entity.FeeAssignmentStatus;
import com.school.management.entity.Payment;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.repository.FeeAssignmentRepository;
import com.school.management.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Fee reports. Pending/overdue derived; class-wise collection. */
@Service
public class FeeReportService {

    private final FeeAssignmentRepository feeAssignmentRepository;
    private final PaymentRepository paymentRepository;

    public FeeReportService(FeeAssignmentRepository feeAssignmentRepository, PaymentRepository paymentRepository) {
        this.feeAssignmentRepository = feeAssignmentRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional(readOnly = true)
    public FeeSummaryResponse studentSummary(Long studentId, LocalDate from, LocalDate to) {
        List<FeeAssignment> assignments = feeAssignmentRepository.findByStudent_IdOrderByDueDateAsc(studentId);
        return summarize("STUDENT", studentId, from, to, assignments);
    }

    @Transactional(readOnly = true)
    public FeeSummaryResponse sectionSummary(Long sectionId, LocalDate from, LocalDate to) {
        List<FeeAssignment> assignments = feeAssignmentRepository.findByStudent_Section_IdOrderByStudent_IdAsc(sectionId);
        return summarize("SECTION", sectionId, from, to, assignments);
    }

    @Transactional(readOnly = true)
    public CollectionReportResponse classCollection(Long classId, LocalDate from, LocalDate to) {
        List<FeeAssignment> assignments = feeAssignmentRepository.findByStudent_Section_SchoolClass_Id(classId);
        FeeSummaryResponse s = summarize("CLASS", classId, from, to, assignments);
        List<Payment> pays = paymentRepository.findByClassAndDateRange(classId, from != null ? from : LocalDate.of(1970, 1, 1), to != null ? to : LocalDate.now());
        return new CollectionReportResponse(classId, null, from, to, s.totalAssignedMinorUnits(), s.totalCollectedMinorUnits(),
                s.totalOutstandingMinorUnits(), pays.size(), s.collectionPercentage(), List.of());
    }

    @Transactional(readOnly = true)
    public List<PendingFeeResponse> pending(LocalDate asOf) {
        LocalDate today = asOf != null ? asOf : LocalDate.now();
        List<PendingFeeResponse> out = new ArrayList<>();
        for (FeeAssignment a : feeAssignmentRepository.findAll()) {
            FeeCalculation.FeeBalance b = FeeCalculation.compute(a, paymentRepository.findHistoryByAssignment(a.getId()), today);
            if (b.excluded() || b.balanceMinorUnits() <= 0) continue;
            out.add(toPending(a, b, today));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<OverdueFeeResponse> overdue(LocalDate asOf) {
        LocalDate today = asOf != null ? asOf : LocalDate.now();
        List<OverdueFeeResponse> out = new ArrayList<>();
        for (FeeAssignment a : feeAssignmentRepository.findAll()) {
            FeeCalculation.FeeBalance b = FeeCalculation.compute(a, paymentRepository.findHistoryByAssignment(a.getId()), today);
            if (b.overdue()) out.add(toOverdue(a, b, today));
        }
        return out;
    }

    private FeeSummaryResponse summarize(String scopeType, Long scopeId, LocalDate from, LocalDate to, List<FeeAssignment> assignments) {
        long assigned = 0, collected = 0, pending = 0, partial = 0, paid = 0, overdue = 0, cancelled = 0, waived = 0;
        LocalDate today = LocalDate.now();
        for (FeeAssignment a : assignments) {
            FeeCalculation.FeeBalance b = FeeCalculation.compute(a, paymentRepository.findHistoryByAssignment(a.getId()), today);
            if (b.excluded()) { cancelled++; continue; }
            assigned += b.assignedMinorUnits();
            collected += b.collectedMinorUnits();
            switch (b.status()) {
                case PAID -> paid++;
                case PARTIAL -> partial++;
                case WAIVED -> waived++;
                case CANCELLED -> cancelled++;
                case OVERDUE -> overdue++;
                default -> pending++;
            }
            if (b.overdue()) overdue++;
        }
        long outstanding = Math.max(0, assigned - collected);
        double pct = assigned == 0 ? 0.0 : Math.round(100.0 * collected / assigned * 100.0) / 100.0;
        return new FeeSummaryResponse(scopeId, scopeType, from, to, assigned, collected, outstanding,
                pending, partial, paid, overdue, cancelled, waived, pct);
    }

    private PendingFeeResponse toPending(FeeAssignment a, FeeCalculation.FeeBalance b, LocalDate today) {
        Student s = a.getStudent(); Section sec = s.getSection();
        return new PendingFeeResponse(a.getId(), s.getId(), name(s), s.getAdmissionNumber(),
                sec != null && sec.getSchoolClass() != null ? sec.getSchoolClass().getId() : null,
                sec != null && sec.getSchoolClass() != null ? sec.getSchoolClass().getClassName() : null,
                sec != null ? sec.getId() : null, sec != null ? sec.getSectionName() : null,
                a.getFeeStructure().getName(), a.getPeriod(), a.getDueDate(),
                b.assignedMinorUnits(), b.collectedMinorUnits(), b.balanceMinorUnits(), a.getCurrency());
    }

    private OverdueFeeResponse toOverdue(FeeAssignment a, FeeCalculation.FeeBalance b, LocalDate today) {
        Student s = a.getStudent(); Section sec = s.getSection();
        long days = a.getDueDate() != null ? java.time.temporal.ChronoUnit.DAYS.between(a.getDueDate(), today) : 0;
        return new OverdueFeeResponse(a.getId(), s.getId(), name(s), s.getAdmissionNumber(),
                sec != null && sec.getSchoolClass() != null ? sec.getSchoolClass().getId() : null,
                sec != null && sec.getSchoolClass() != null ? sec.getSchoolClass().getClassName() : null,
                sec != null ? sec.getId() : null, sec != null ? sec.getSectionName() : null,
                a.getFeeStructure().getName(), a.getPeriod(), a.getDueDate(), days,
                b.assignedMinorUnits(), b.collectedMinorUnits(), b.balanceMinorUnits(), a.getCurrency());
    }

    private String name(Student s) {
        if (s == null) return null;
        if (s.getFirstName() == null) return s.getLastName();
        if (s.getLastName() == null) return s.getFirstName();
        return s.getFirstName() + " " + s.getLastName();
    }
}
