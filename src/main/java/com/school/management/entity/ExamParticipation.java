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
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

@Entity
@Table(name = "exam_participations")
public class ExamParticipation {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_subject_id", nullable = false)
    private ExamSubject examSubject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExamParticipationStatus status = ExamParticipationStatus.ELIGIBLE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Version @Column(nullable = false)
    private Long version = 0L;

    public ExamParticipation() {}

    @PrePersist
    void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); if (status == null) status = ExamParticipationStatus.ELIGIBLE; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ExamSubject getExamSubject() { return examSubject; }
    public void setExamSubject(ExamSubject examSubject) { this.examSubject = examSubject; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public ExamParticipationStatus getStatus() { return status; }
    public void setStatus(ExamParticipationStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Long getVersion() { return version; }
}
