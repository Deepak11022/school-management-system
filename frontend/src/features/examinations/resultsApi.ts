/**
 * Examination Management — Results API
 * Consumes /api/results endpoints.
 * Mirrors backend ResultResponse/ReportCardResponse DTOs.
 * Students can only see their own results; admins/teachers see broader sets.
 */

import { apiClient } from '../../lib/apiClient';

export interface StudentResultDetail {
  studentId: number;
  studentName: string;
  admissionNumber: string;
  examinationId: number;
  examinationName: string;
  academicYearLabel: string;
  totalMarksObtained: number;
  totalMaxMarks: number;
  percentage: number;
  grade: string;
  passed: boolean;
  published: boolean;
}

export interface StudentExaminationResult {
  examinationId: number;
  examinationName: string;
  academicYearLabel: string;
  totalMarksObtained: number;
  totalMaxMarks: number;
  percentage: number;
  grade: string;
  passed: boolean;
  subjects: {
    subjectId: number;
    subjectName: string;
    marksObtained: number;
    maxMarks: number;
    passMarks: number;
    absent: boolean;
    grade: string;
    passed: boolean;
  }[];
}

export const resultsApi = {
  /** List all examinations the student has results for (read-only, authenticated user). */
  listStudent: async (): Promise<StudentExaminationResult> => {
    const { data } = await apiClient.get('/api/results/student');
    return data;
  },

  /** Get published results for a specific examination. */
  getPublished: async (examinationId: number): Promise<StudentExaminationResult> => {
    const { data } = await apiClient.get(`/api/results/student/published?examinationId=${examinationId}`);
    return data;
  },

  /** Admin: list all students' result summaries for an examination. */
  listAdmin: async (examinationId: number): Promise<StudentResultDetail[]> => {
    const { data } = await apiClient.get(`/api/results/exam/${examinationId}`);
    return data;
  },
};