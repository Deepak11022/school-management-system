-- V6: additive student profile fields (approved). No drops/renames/resets.
-- Idempotent for MySQL 8.0 (uses information_schema checks).
SET @db := DATABASE();

SET @sql := (SELECT IF(COUNT(*)=0,'ALTER TABLE students ADD COLUMN roll_number VARCHAR(50) NULL AFTER admission_number','SELECT 1')
  FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='students' AND COLUMN_NAME='roll_number');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*)=0,'ALTER TABLE students ADD COLUMN father_name VARCHAR(150) NULL AFTER gender','SELECT 1')
  FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='students' AND COLUMN_NAME='father_name');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*)=0,'ALTER TABLE students ADD COLUMN mother_name VARCHAR(150) NULL AFTER father_name','SELECT 1')
  FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='students' AND COLUMN_NAME='mother_name');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*)=0,'ALTER TABLE students ADD COLUMN email VARCHAR(150) NULL AFTER phone','SELECT 1')
  FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='students' AND COLUMN_NAME='email');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*)=0,'ALTER TABLE students ADD COLUMN academic_year_id BIGINT NULL AFTER section_id','SELECT 1')
  FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='students' AND COLUMN_NAME='academic_year_id');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*)=0,'CREATE INDEX idx_students_roll_number ON students (roll_number)','SELECT 1')
  FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='students' AND INDEX_NAME='idx_students_roll_number');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*)=0,'CREATE INDEX idx_students_academic_year_id ON students (academic_year_id)','SELECT 1')
  FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='students' AND INDEX_NAME='idx_students_academic_year_id');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @fk_exists := (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA=@db AND TABLE_NAME='students' AND CONSTRAINT_NAME='fk_students_academic_year');
SET @ay_exists := (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=@db AND TABLE_NAME='academic_years');
SET @sql := IF(@fk_exists=0 AND @ay_exists>0,'ALTER TABLE students ADD CONSTRAINT fk_students_academic_year FOREIGN KEY (academic_year_id) REFERENCES academic_years(id)','SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
