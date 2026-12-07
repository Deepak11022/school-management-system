/** Examination Management - Feature Index
 * Exports types, APIs, schemas, and components for use across the application.
 * Follows the same pattern as features/fees/index.ts (from Stage D).
 */

export type {
  AcademicYear,
  Examination,
  ExamSubject,
  MarkEntry,
  StudentMarkResult,
  ResultSummary,
  ReportCard,
  ExamType,
  ExamStatus,
} from './examinationTypes';

export * from './examinationSchemas';
export * from './academicYearApi';
export * from './marksApi';
export * from './resultsApi';

// Selective exports from examinationReportsApi (avoid ambiguity with ReportCardResponse)
export { examinationReportsApi } from './examinationReportsApi';

// Selective exports from examinationApi (avoid ambiguity with type re-exports)
export { examinationsApi, examSubjectsApi } from './examinationApi';