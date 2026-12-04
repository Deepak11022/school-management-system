-- Phase 5 Attendance Management.
-- ADDITIVE ONLY: creates a new `attendance` table. Does NOT drop, truncate,
-- reset, or alter any existing table. Safe on the existing school_management schema.
-- Existing 58-test baseline unaffected. Reversible by dropping only `attendance`.
-- (No destructive migration. No `flyway clean`. Flyway history is created by Flyway.)

CREATE TABLE attendance (
    id               BIGINT NOT NULL AUTO_INCREMENT,
    student_id       BIGINT NOT NULL,
    section_id       BIGINT NOT NULL,
    subject_id       BIGINT NULL,
    marked_by        BIGINT NULL,
    attendance_date  DATE   NOT NULL,
    status           VARCHAR(20) NOT NULL,
    remarks          TEXT   NULL,
    created_at       DATETIME NOT NULL,
    updated_at       DATETIME NULL,
    version          BIGINT NOT NULL DEFAULT 0,

    PRIMARY KEY (id),

    -- Duplicate attendance prevention: one record per student per day.
    CONSTRAINT uq_attendance_student_date UNIQUE (student_id, attendance_date),

    CONSTRAINT fk_attendance_student   FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_attendance_section   FOREIGN KEY (section_id) REFERENCES sections (id),
    CONSTRAINT fk_attendance_subject   FOREIGN KEY (subject_id) REFERENCES subjects (id),
    CONSTRAINT fk_attendance_marked_by FOREIGN KEY (marked_by)  REFERENCES users (id) ON DELETE SET NULL,

    CONSTRAINT chk_attendance_status CHECK (status IN
        ('PRESENT', 'ABSENT', 'LATE', 'EXCUSED', 'HALF_DAY', 'ON_LEAVE')),

    INDEX idx_attendance_section_date (section_id, attendance_date),
    INDEX idx_attendance_student_date (student_id, attendance_date),
    INDEX idx_attendance_subject      (subject_id),
    INDEX idx_attendance_marked_by    (marked_by),
    INDEX idx_attendance_date         (attendance_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
