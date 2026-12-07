/** Examination Management — Zod Schemas */
import { z } from 'zod';

// --- Academic Year ---

export const academicYearSchema = z.object({
  id: z.number().int().positive(),
  label: z.string().trim().max(20),
  startDate: z.string().datetime(),
  endDate: z.string().datetime(),
  active: z.boolean(),
});

export type AcademicYearForm = z.infer<typeof academicYearSchema>;

export const academicYearFormDefaults: AcademicYearForm = {
  id: 0,
  label: '',
  startDate: '',
  endDate: '',
  active: false,
};

// --- Examination ---

export const examinationSchema = z.object({
  id: z.number().int().positive().optional(),
  name: z.string().trim().nonempty().max(150),
  code: z.string().trim().max(50),
  examType: z.enum(['UNIT_TEST', 'MID_TERM', 'FINAL', 'PRACTICAL', 'QUIZ', 'OTHER']),
  academicYearId: z.number().int().positive(),
  classId: z.number().int().positive().optional(),
  sectionId: z.number().int().positive().optional(),
  status: z.enum(['DRAFT', 'SCHEDULED', 'ONGOING', 'PUBLISHED', 'CANCELLED']),
  remarks: z.string().trim().max(500).optional(),
});

export type ExaminationForm = z.infer<typeof examinationSchema>;

export const examinationFormDefaults: ExaminationForm = {
  id: undefined,
  name: '',
  code: '',
  examType: 'UNIT_TEST',
  academicYearId: 0,
  classId: undefined,
  sectionId: undefined,
  status: 'DRAFT',
  remarks: undefined,
};

// --- Exam Subject ---

export const examSubjectSchema = z.object({
  id: z.number().int().positive().optional(),
  subjectId: z.number().int().positive(),
  examDate: z.string().datetime(),
  startTime: z.string().trim(),
  endTime: z.string().trim(),
  durationMinutes: z.number().int().positive(),
  maxMarks: z.number().min(0.01).max(999999),
  passMarks: z.number().min(0).max(999999),
  room: z.string().trim().max(50).optional(),
  remarks: z.string().trim().max(500).optional(),
});

export type ExamSubjectForm = z.infer<typeof examSubjectSchema>;

export const examSubjectFormDefaults: ExamSubjectForm = {
  id: undefined,
  subjectId: 0,
  examDate: '',
  startTime: '09:00',
  endTime: '10:00',
  durationMinutes: 60,
  maxMarks: 100,
  passMarks: 40,
  room: undefined,
  remarks: undefined,
};

// --- Mark Entry ---

export const markEntrySchema = z.object({
  studentId: z.number().int().positive(),
  isAbsent: z.boolean(),
  marksObtained: z.number().min(0).max(999999).optional(),
  remarks: z.string().trim().max(500).optional(),
});

export type MarkEntryForm = z.infer<typeof markEntrySchema>;

export const markEntryFormDefaults: MarkEntryForm = {
  studentId: 0,
  isAbsent: false,
  marksObtained: undefined,
  remarks: undefined,
};

// --- Result / Report Card types are read-only; no schemas needed for API responses ---