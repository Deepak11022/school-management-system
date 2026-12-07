/**
 * Examination Management — Examination Reports / Report Cards API
 * Consumes /api/reports/cards endpoints.
 * Mirrors backend ReportCardResponse DTO.
 * Report cards are JSON-based; do not generate PDFs.
 * Do not expose another student's report card.
 */

import { apiClient } from '../../lib/apiClient';

export interface ReportCardSummary {
  studentId: number;
  studentName: string;
  admissionNumber: string;
  className: string;
  sectionName: string;
  academicYearLabel: string;
  totalMarksObtained: number;
  totalMaxMarks: number;
  percentage: number;
  grade: string;
  passed: boolean;
  published: boolean;
}

export interface ReportCardExamination {
  examinationId: number;
  examinationName: string;
  academicYearLabel: string;
  totalMarksObtained: number;
  totalMaxMarks: number;
  percentage: number;
  grade: string;
  passed: boolean;
  published: boolean;
  subjects: {
    subjectId: number;
    subjectName: string;
    code: string;
    maxMarks: number;
    passMarks: number;
    marksObtained: number;
    absent: boolean;
    grade: string;
    passed: boolean;
  }[];
}

export interface ReportCardResponse {
  studentId: number;
  studentName: string;
  admissionNumber: string;
  className: string;
  sectionName: string;
  academicYearLabel: string;
  totalMarksObtained: number;
  totalMaxMarks: number;
  percentage: number;
  grade: string;
  passed: boolean;
  examinations: ReportCardExamination[];
}

export const examinationReportsApi: {
  getCurrentStudent: () => Promise<ReportCardResponse>;
  getByStudentId: (studentId: number) => Promise<ReportCardResponse>;
  listPublished: () => Promise<ReportCardResponse[]>;
} = {
  /** Get the report card for the authenticated student (uses /me ownership). */
  getCurrentStudent: async (): Promise<ReportCardResponse> => {
    const { data } = await apiClient.get('/api/reports/cards/me');
    return data;
  },

  /** Get report card for a specific student ID (admin/authorized only). */
  getByStudentId: async (studentId: number): Promise<ReportCardResponse> => {
    const { data } = await apiClient.get(`/api/reports/cards/student/${studentId}`);
    return data;
  },

  /** List published report cards (admin view). */
  listPublished: async (): Promise<ReportCardResponse[]> => {
    const { data } = await apiClient.get('/api/reports/cards/published');
    return data;
  },
};