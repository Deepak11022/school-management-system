package com.school.management.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Student fee assignment. UNIQUE(student_id, fee_structure_id, period).
 * `assigned_amount_minor_units` = ORIGINAL assigned fee (never silently changed;
 * auditable adjustments are separate append-only `payments` ADJUSTMENT rows).
 * Cannot be deleted once payment history exists. `@Version`.
 */
@Entity
@Table(name = "fee_assignments")
public class FeeAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fee_structure_id", nullable = false)
    private FeeStructure feeStructure;

    /** Canonical period format (see FeePeriod): ONE_TIME / YYYY-MM / YYYY-Qn / YYYY / YYYY-Tn. */
    @Column(nullable = false, length = 20)
    private String period;

    @Column(name = "assigned_amount_minor_units", nullable = false)
    private Long assignedAmountMinorUnits;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FeeAssignmentStatus status = FeeAssignmentStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_by")
    private User assignedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    public FeeAssignment() {}

    @PrePersist
    void onCreate() { LocalDateTime n = LocalDateTime.now(); if (createdAt == null) createdAt = n; updatedAt = n; if (status == null) status = FeeAssignmentStatus.PENDING; }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public FeeStructure getFeeStructure() { return feeStructure; }
    public void setFeeStructure(FeeStructure feeStructure) { this.feeStructure = feeStructure; }
    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = period; }
    public Long getAssignedAmountMinorUnits() { return assignedAmountMinorUnits; }
    public void setAssignedAmountMinorUnits(Long assignedAmountMinorUnits) { this.assignedAmountMinorUnits = assignedAmountMinorUnits; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public FeeAssignmentStatus getStatus() { return status; }
    public void setStatus(FeeAssignmentStatus status) { this.status = status; }
    public User getAssignedBy() { return assignedBy; }
    public void setAssignedBy(User assignedBy) { this.assignedBy = assignedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public Long getVersion() { return version; }
}
