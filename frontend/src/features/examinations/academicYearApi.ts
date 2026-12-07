/**
 * Examination Management — Academic Year API
 * Consumes /api/academic-years endpoints.
 * Mirrors backend AcademicYearRequest/Response DTOs.
 */

import { apiClient } from '../../lib/apiClient';

export interface AcademicYearListItem {
  id: number;
  label: string;
  startDate: string;     // LocalDate formatted as ISO string
  endDate: string;       // LocalDate formatted as ISO string
  active: boolean;
}

export const academicYearApi = {
  list: async (): Promise<AcademicYearListItem[]> => {
    const { data } = await apiClient.get('/api/academic-years');
    return data;
  },
  create: async (payload: {
    label: string;       // Format: YYYY-YYYY
    startDate: string;   // ISO LocalDate
    endDate: string;     // ISO LocalDate
    active: boolean;
  }): Promise<AcademicYearListItem> => {
    const { data } = await apiClient.post('/api/academic-years', payload);
    return data;
  },
};