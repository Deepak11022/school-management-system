-- Phase 7 Examination Management. ADDITIVE ONLY.
-- No DROP/ALTER/TRUNCATE/CLEAN. No change to existing tables. Next after V1/V2/V3.
-- ddl-auto=validate: mappings must match exactly.

CREATE TABLE academic_years (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    label       VARCHAR(20) NOT NULL,
    start_date  DATE NOT NULL,
    end_date    DATE NOT NULL,
    active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_academic_year_label UNIQUE (label),
    CONSTRAINT chk_academic_year_dates CHECK (end_date > start_date),
    INDEX idx_academic_year_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE examinations (
    id              BIGINT NOT NULL AUTO_INCREMENT,
    name            VARCHAR(150) NOT NULL,
    code            VARCHAR(50) NOT NULL,
    exam_type       VARCHAR(30) NOT NULL,
    academic_year_id BIGINT NOT NULL,
    class_id        BIGINT NOT NULL,
    section_id      BIGINT NULL,
    status          VARCHAR(20) NOT NULL,
    published_at    DATETIME NULL,
    created_by      BIGINT NULL,
    created_at      DATETIME NOT NULL,
    updated_at      DATETIME NULL,
    version         BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uq_examination_code UNIQUE (code),
    CONSTRAINT chk_exam_type CHECK (exam_type IN ('UNIT_TEST','MID_TERM','FINAL','PRACTICAL','QUIZ','OTHER')),
    CONSTRAINT chk_exam_status CHECK (status IN ('DRAFT','SCHEDULED','ONGOING','PUBLISHED','CANCELLED')),
    CONSTRAINT fk_exam_year FOREIGN KEY (academic_year_id) REFERENCES academic_years(id) ON DELETE RESTRICT,
    CONSTRAINT fk_exam_class FOREIGN KEY (class_id) REFERENCES classes(id) ON DELETE RESTRICT,
    CONSTRAINT fk_exam_section FOREIGN KEY (section_id) REFERENCES sections(id) ON DELETE RESTRICT,
    CONSTRAINT fk_exam_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_exam_year (academic_year_id),
    INDEX idx_exam_class_section (class_id, section_id),
    INDEX idx_exam_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE exam_subjects (
    id                BIGINT NOT NULL AUTO_INCREMENT,
    examination_id    BIGINT NOT NULL,
    subject_id        BIGINT NOT NULL,
    exam_date         DATE NOT NULL,
    start_time        TIME NOT NULL,
    end_time          TIME NOT NULL,
    duration_minutes  INT NOT NULL,
    max_marks         DECIMAL(6,2) NOT NULL,
    pass_marks        DECIMAL(6,2) NOT NULL,
    room              VARCHAR(50) NULL,
    remarks           TEXT NULL,
    created_at        DATETIME NOT NULL,
    updated_at        DATETIME NULL,
    version           BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uq_exam_subject UNIQUE (examination_id, subject_id),
    CONSTRAINT chk_exam_marks CHECK (max_marks > 0 AND pass_marks >= 0 AND pass_marks <= max_marks),
    CONSTRAINT chk_exam_times CHECK (end_time > start_time AND duration_minutes > 0),
    CONSTRAINT fk_exsub_exam FOREIGN KEY (examination_id) REFERENCES examinations(id) ON DELETE RESTRICT,
    CONSTRAINT fk_exsub_subject FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE RESTRICT,
    INDEX idx_exsub_exam (examination_id),
    INDEX idx_exsub_schedule (exam_date, start_time, end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE exam_participations (
    id               BIGINT NOT NULL AUTO_INCREMENT,
    exam_subject_id  BIGINT NOT NULL,
    student_id       BIGINT NOT NULL,
    status           VARCHAR(20) NOT NULL,
    created_at       DATETIME NOT NULL,
    version          BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uq_exam_participation UNIQUE (exam_subject_id, student_id),
    CONSTRAINT chk_participation_status CHECK (status IN ('ELIGIBLE','ABSENT','PRESENT')),
    CONSTRAINT fk_part_exsub FOREIGN KEY (exam_subject_id) REFERENCES exam_subjects(id) ON DELETE RESTRICT,
    CONSTRAINT fk_part_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE RESTRICT,
    INDEX idx_part_exsub (exam_subject_id),
    INDEX idx_part_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE student_marks (
    id                  BIGINT NOT NULL AUTO_INCREMENT,
    exam_subject_id     BIGINT NOT NULL,
    student_id          BIGINT NOT NULL,
    marks_obtained      DECIMAL(6,2) NULL,
    is_absent           BOOLEAN NOT NULL DEFAULT FALSE,
    grade               VARCHAR(10) NULL,
    passed              BOOLEAN NOT NULL DEFAULT FALSE,
    remarks             VARCHAR(500) NULL,
    entered_by          BIGINT NULL,
    entered_at          DATETIME NULL,
    published_at        DATETIME NULL,
    created_at          DATETIME NOT NULL,
    updated_at          DATETIME NULL,
    version             BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uq_student_mark UNIQUE (exam_subject_id, student_id),
    CONSTRAINT chk_marks CHECK ((is_absent = TRUE AND marks_obtained IS NULL)
                                OR (is_absent = FALSE AND marks_obtained >= 0)),
    CONSTRAINT fk_marks_exsub FOREIGN KEY (exam_subject_id) REFERENCES exam_subjects(id) ON DELETE RESTRICT,
    CONSTRAINT fk_marks_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE RESTRICT,
    CONSTRAINT fk_marks_entered_by FOREIGN KEY (entered_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_marks_exsub (exam_subject_id),
    INDEX idx_marks_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE grade_rules (
    id               BIGINT NOT NULL AUTO_INCREMENT,
    academic_year_id BIGINT NULL,
    min_percentage   DECIMAL(5,2) NOT NULL,
    max_percentage   DECIMAL(5,2) NOT NULL,
    grade            VARCHAR(10) NOT NULL,
    grade_point      DECIMAL(3,2) NULL,
    is_pass          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at       DATETIME NOT NULL,
    version          BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT chk_grade_range CHECK (max_percentage >= min_percentage AND min_percentage >= 0 AND max_percentage <= 100),
    CONSTRAINT fk_grade_year FOREIGN KEY (academic_year_id) REFERENCES academic_years(id) ON DELETE RESTRICT,
    INDEX idx_grade_year (academic_year_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
