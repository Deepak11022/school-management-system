import { apiClient } from '../../lib/apiClient';
import type { AssignSectionsRequest, AssignSubjectsRequest, Teacher, TeacherRequest } from '../../types/api';

export const teacherApi = {
  getAll: async (active?: boolean): Promise<Teacher[]> => {
    const { data } = await apiClient.get<Teacher[]>('/api/teachers', {
      params: active === undefined ? {} : { active },
    });
    return data;
  },

  getById: async (id: number): Promise<Teacher> => {
    const { data } = await apiClient.get<Teacher>(`/api/teachers/${id}`);
    return data;
  },

  search: async (params: {
    name?: string;
    employeeId?: string;
    email?: string;
    active?: boolean;
    sectionId?: number;
    subjectId?: number;
  }): Promise<Teacher[]> => {
    const { data } = await apiClient.get<Teacher[]>('/api/teachers/search', { params });
    return data;
  },

  create: async (request: TeacherRequest): Promise<Teacher> => {
    const { data } = await apiClient.post<Teacher>('/api/teachers', request);
    return data;
  },

  update: async (id: number, request: TeacherRequest): Promise<Teacher> => {
    const { data } = await apiClient.put<Teacher>(`/api/teachers/${id}`, request);
    return data;
  },

  remove: async (id: number): Promise<void> => {
    await apiClient.delete(`/api/teachers/${id}`);
  },

  deactivate: async (id: number): Promise<Teacher> => {
    const { data } = await apiClient.patch<Teacher>(`/api/teachers/${id}/deactivate`);
    return data;
  },

  activate: async (id: number): Promise<Teacher> => {
    const { data } = await apiClient.patch<Teacher>(`/api/teachers/${id}/activate`);
    return data;
  },

  assignSections: async (id: number, sectionIds: number[]): Promise<Teacher> => {
    const { data } = await apiClient.put<Teacher>(`/api/teachers/${id}/sections`, { sectionIds } satisfies AssignSectionsRequest);
    return data;
  },

  assignSubjects: async (id: number, subjectIds: number[]): Promise<Teacher> => {
    const { data } = await apiClient.put<Teacher>(`/api/teachers/${id}/subjects`, { subjectIds } satisfies AssignSubjectsRequest);
    return data;
  },

  assignedSections: async (id: number): Promise<Array<{ id: number; sectionName: string; classId: number; className: string | null }>> => {
    const { data } = await apiClient.get(`/api/teachers/${id}/sections`);
    return data;
  },

  assignedSubjects: async (id: number): Promise<Array<{ id: number; subjectName: string; subjectCode: string | null }>> => {
    const { data } = await apiClient.get<Array<{ id: number; subjectName: string; subjectCode: string | null }>>(`/api/teachers/${id}/subjects`);
    return data;
  },

  /** GET /api/teachers/me - the signed-in teacher's own teacher profile. */
  me: async (): Promise<Teacher> => {
    const { data } = await apiClient.get<Teacher>(`/api/teachers/me`);
    return data;
  },
};
