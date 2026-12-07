/** Examination Management - Types */
import { z } from 'zod';

// Backend enums (mapped from entity/ExamStatus.java and entity/ExamType.java)
export const ExamStatus = {
  DRAFT: 'DRAFT',
  SCHEDULED: 'SCHEDULED',
  ONGOING: 'ONGOING',
  PUBLISHED: 'PUBLISHED',
  CANCELLED: 'CANCELLED',
};

export const ExamType = {
  UNIT_TEST: 'UNIT_TEST',
  MID_TERM: 'MID_TERM',
  FINAL: 'FINAL',
  PRACTICAL: 'PRACTICAL',
  QUIZ: 'QUIZ',
  OTHER: 'OTHER',
};

// Zod schemas for runtime validation (mirror backend jakarta.validation constraints)
export const examTypeSchema = z.enum(['UNIT_TEST', 'MID_TERM', 'FINAL', 'PRACTICAL', 'QUIZ', 'OTHER']);
export const examStatusSchema = z.enum(['DRAFT', 'SCHEDULED', 'ONGOING', 'PUBLISHED', 'CANCELLED']);

export type ExamType = z.infer<typeof examTypeSchema>;
export type ExamStatus = z.infer<typeof examStatusSchema>;

// Java integer types (backend uses Long but frontend uses number)
export type Long = number;

// Date types (backend uses LocalDate/LocalTime but frontend uses ISO strings)
export type LocalDate = string;
export type LocalTime = string;

// BigDecimal type (backend uses BigDecimal but frontend uses number with precision)
export type BigDecimal = number;

// ---------------------------------------------------------------------------
// Domain interfaces – mapped to backend DTOs
// ---------------------------------------------------------------------------

export interface AcademicYear {
  id: number;
  label: string;        // Format: YYYY-YYYY
  startDate: string;    // Format: YYYY-YYYY
  endDate: string;      // Format: YYYY-YYYY
  active: boolean;
}

export interface Examination {
  id: number;
  name: string;
  code: string;
  examType: ExamType;
  academicYear?: AcademicYear;  // Optional, may be referenced by ID
  className?: string;
  sectionName?: string;
  status: ExamStatus;
  publishedAt?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ExamSubject {
  id: number;
  examination: Examination;
  subject: {
    id: number;
    name: string;
    code: string;
  };
  examDate: string;           // ISO date string (was LocalDate)
  startTime: string;          // ISO time string (was LocalTime)
  endTime: string;            // ISO time string (was LocalTime)
  durationMinutes: number;
  maxMarks: number;           // Was BigDecimal – frontend uses number
  passMarks: number;          // Was BigDecimal – frontend uses number
  room?: string;
  remarks?: string;
}

export interface MarkEntry {
  studentId: number;          // Was Long – frontend uses number
  studentName: string;
  admissionNumber?: string;
  isAbsent: boolean;
  marksObtained?: number;     // Was BigDecimal – frontend uses number
  remarks?: string;
}

export interface StudentMarkResult {
  id: number;                 // Was Long – frontend uses number
  examSubjectId: number;      // Was Long – frontend uses number
  examinationId: number;      // Was Long – frontend uses number
  examinationName: string;
  subjectId: number;          // Was Long – frontend uses number
  subjectName: string;
  admissionNumber: string;
  studentName: string;
  marksObtained: number;      // Was BigDecimal – frontend uses number
  maxMarks: number;           // Was BigDecimal – frontend uses number
  passMarks: number;          // Was BigDecimal – frontend uses number
  absent: boolean;
  grade: string;
  passed: boolean;
  remarks?: string;
  enteredAt: Date;
  publishedAt?: Date;
}

export interface ResultSummary {
  examinationId: number;      // Was Long – frontend uses number
  examinationName: string;
  academicYearLabel: string;
  totalMarksObtained: number; // Was BigDecimal – frontend uses number
  totalMaxMarks: number;      // Was BigDecimal – frontend uses number
  percentage: number;         // Was BigDecimal – frontend uses number
  grade: string;
  passed: boolean;
  published: boolean;
}

export interface ReportCard {
  studentId: number;          // Was Long – frontend uses number
  studentName: string;
  admissionNumber: string;
  className: string;
  sectionName: string;
  academicYearLabel: string;
  totalMarksObtained: number; // Was BigDecimal – frontend uses number
  totalMaxMarks: number;      // Was BigDecimal – frontend uses number
  percentage: number;         // Was BigDecimal – frontend uses number
  grade: string;
  passed: boolean;
  examinations: ResultSummary[];
  published: boolean;
}