/**
 * Examination Management — Marks API
 * Consumes /api/marks endpoints.
 * Mirrors backend MarkEntryRequest/StudentMarkResponse DTOs.
 * Backend rules:
 *   - isAbsent=true REQUIRES marksObtained==null
 *   - Marks cannot be negative, cannot exceed max marks
 *   - Required fields cannot be empty
 */

import { apiClient } from '../../lib/apiClient';

export interface MarksEntryForm {
  studentId: number;
  isAbsent: boolean;
  marksObtained?: number;
  remarks?: string;
}

export interface StudentMarkListItem {
  id: number;
  examinationName: string;
  subjectName: string;
  admissionNumber: string;
  studentName: string;
  marksObtained: number;
  maxMarks: number;
  passMarks: number;
  absent: boolean;
  grade: string;
  passed: boolean;
}

export const marksApi = {
  listByExamination: async (examinationId: number): Promise<StudentMarkListItem[]> => {
    const { data } = await apiClient.get(`/api/marks/exam/${examinationId}`);
    return data;
  },

  /** Submit a single mark entry for a student. */
  entry: async (payload: MarksEntryForm): Promise<StudentMarkListItem> => {
    const { data } = await apiClient.post('/api/marks', payload);
    return data;
  },

  /** Retrieve the most recent mark entry for a student in an examination. */
  get: async (studentId: number, examinationId: number): Promise<StudentMarkListItem> => {
    const { data } = await apiClient.get(`/api/marks/student/${studentId}/exam/${examinationId}`);
    return data;
  },

  /** Update an existing mark entry. */
  update: async (payload: MarksEntryForm): Promise<StudentMarkListItem> => {
    const { data } = await apiClient.put('/api/marks', payload);
    return data;
  },
};