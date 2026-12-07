import { apiClient } from '../../lib/apiClient';
import type { SchoolClass, SchoolClassRequest } from '../../types/api';

export const classApi = {
  getAll: async (): Promise<SchoolClass[]> => {
    const { data } = await apiClient.get<SchoolClass[]>('/api/classes');
    return data;
  },

  getById: async (id: number): Promise<SchoolClass> => {
    const { data } = await apiClient.get<SchoolClass>(`/api/classes/${id}`);
    return data;
  },

  create: async (request: SchoolClassRequest): Promise<SchoolClass> => {
    const { data } = await apiClient.post<SchoolClass>('/api/classes', request);
    return data;
  },

  update: async (id: number, request: SchoolClassRequest): Promise<SchoolClass> => {
    const { data } = await apiClient.put<SchoolClass>(`/api/classes/${id}`, request);
    return data;
  },

  remove: async (id: number): Promise<void> => {
    await apiClient.delete(`/api/classes/${id}`);
  },
};
