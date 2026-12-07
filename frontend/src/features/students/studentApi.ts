import { apiClient } from '../../lib/apiClient';
import type { Student, StudentRequest } from '../../types/api';

export const studentApi = {
  getAll: async (params?: { sectionId?: number; classId?: number; academicYearId?: number; q?: string }): Promise<Student[]> => {
    const { data } = await apiClient.get<Student[]>('/api/students', { params });
    return data;
  },

  getById: async (id: number): Promise<Student> => {
    const { data } = await apiClient.get<Student>(`/api/students/${id}`);
    return data;
  },

  create: async (request: StudentRequest): Promise<Student> => {
    const { data } = await apiClient.post<Student>('/api/students', request);
    return data;
  },

  update: async (id: number, request: StudentRequest): Promise<Student> => {
    const { data } = await apiClient.put<Student>(`/api/students/${id}`, request);
    return data;
  },

  delete: async (id: number): Promise<void> => {
    await apiClient.delete(`/api/students/${id}`);
  },
};
