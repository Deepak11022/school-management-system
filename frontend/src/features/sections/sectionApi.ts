import { apiClient } from '../../lib/apiClient';
import type { Section, SectionRequest } from '../../types/api';

export const sectionApi = {
  getAll: async (): Promise<Section[]> => {
    const { data } = await apiClient.get<Section[]>('/api/sections');
    return data;
  },

  getById: async (id: number): Promise<Section> => {
    const { data } = await apiClient.get<Section>(`/api/sections/${id}`);
    return data;
  },

  create: async (request: SectionRequest): Promise<Section> => {
    const { data } = await apiClient.post<Section>('/api/sections', request);
    return data;
  },

  update: async (id: number, request: SectionRequest): Promise<Section> => {
    const { data } = await apiClient.put<Section>(`/api/sections/${id}`, request);
    return data;
  },

  remove: async (id: number): Promise<void> => {
    await apiClient.delete(`/api/sections/${id}`);
  },
};
