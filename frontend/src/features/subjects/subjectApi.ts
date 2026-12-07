import { apiClient } from '../../lib/apiClient';
import type { Subject, SubjectRequest } from '../../types/api';

export const subjectApi = {
  getAll: async (): Promise<Subject[]> => {
    const { data } = await apiClient.get<Subject[]>('/api/subjects');
    return data;
  },

  getById: async (id: number): Promise<Subject> => {
    const { data } = await apiClient.get<Subject>(`/api/subjects/${id}`);
    return data;
  },

  create: async (request: SubjectRequest): Promise<Subject> => {
    const { data } = await apiClient.post<Subject>('/api/subjects', request);
    return data;
  },

  update: async (id: number, request: SubjectRequest): Promise<Subject> => {
    const { data } = await apiClient.put<Subject>(`/api/subjects/${id}`, request);
    return data;
  },

  remove: async (id: number): Promise<void> => {
    await apiClient.delete(`/api/subjects/${id}`);
  },
};
