import { apiClient } from '../../lib/apiClient';

export interface AcademicYearOption {
  id: number;
  label: string;
  startDate?: string | null;
  endDate?: string | null;
  active?: boolean;
}

export const academicYearApi = {
  getAll: async (): Promise<AcademicYearOption[]> => {
    const { data } = await apiClient.get<AcademicYearOption[]>('/api/academic-years');
    return data;
  },
};
