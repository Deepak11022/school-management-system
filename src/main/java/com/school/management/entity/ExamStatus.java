package com.school.management.entity;

/** DRAFT -> SCHEDULED -> ONGOING -> PUBLISHED. CANCELLED allowed from pre-publish states. */
public enum ExamStatus {
    DRAFT, SCHEDULED, ONGOING, PUBLISHED, CANCELLED
}
