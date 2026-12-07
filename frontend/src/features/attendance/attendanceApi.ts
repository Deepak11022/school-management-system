import { apiClient } from '../../lib/apiClient';
import type { Page } from '../../types/api';
import type {
  Attendance,
  AttendanceRequest,
  AttendanceStatusValue,
  AttendanceSummary,
  BulkAttendanceRequest,
  BulkAttendanceResultResponse,
} from './attendanceTypes';

export const attendanceApi = {
  /** POST /api/attendance - mark attendance for one student on one date. */
  create: async (request: AttendanceRequest): Promise<Attendance> => {
    const { data } = await apiClient.post<Attendance>('/api/attendance', request);
    return data;
  },

  /** POST /api/attendance/bulk - bulk-mark a whole section roster for one date. */
  createBulk: async (request: BulkAttendanceRequest): Promise<BulkAttendanceResultResponse> => {
    const { data } = await apiClient.post<BulkAttendanceResultResponse>('/api/attendance/bulk', request);
    return data;
  },

  /** GET /api/attendance/section/{sectionId}/date/{date} - one date, one section. */
  bySectionAndDate: async (sectionId: number, attendanceDate: string): Promise<Attendance[]> => {
    const { data } = await apiClient.get<Attendance[]>(`/api/attendance/section/${sectionId}/date/${attendanceDate}`);
    return data;
  },

  /** GET /api/attendance/section/{sectionId}/summary?from=&to= - section attendance summary. */
  sectionSummary: async (sectionId: number, from?: string, to?: string): Promise<AttendanceSummary> => {
    const { data } = await apiClient.get<AttendanceSummary>(`/api/attendance/section/${sectionId}/summary`, {
      params: { from: from ?? undefined, to: to ?? undefined },
    });
    return data;
  },

  /** GET /api/attendance/student/{studentId}/summary?from=&to= - student attendance summary. */
  studentSummary: async (studentId: number, from?: string, to?: string): Promise<AttendanceSummary> => {
    const { data } = await apiClient.get<AttendanceSummary>(`/api/attendance/student/${studentId}/summary`, {
      params: { from: from ?? undefined, to: to ?? undefined },
    });
    return data;
  },

  /** GET /api/attendance/student/{studentId}/monthly?year=&month= - monthly student attendance summary. */
  studentMonthly: async (studentId: number, year: number, month: number): Promise<AttendanceSummary> => {
    const { data } = await apiClient.get<AttendanceSummary>(`/api/attendance/student/${studentId}/monthly`, {
      params: { year, month },
    });
    return data;
  },

  /** GET /api/attendance/me - the signed-in student's own attendance history. */
  myAttendance: async (from?: string, to?: string, page = 0, size = 100): Promise<Page<Attendance>> => {
    const { data } = await apiClient.get<Page<Attendance>>('/api/attendance/me', {
      params: { from: from ?? undefined, to: to ?? undefined, page, size },
    });
    return data;
  },

  /** GET /api/attendance - filtered attendance records (admin/teacher/student scoped by backend). */
  list: async (params: { sectionId?: number; studentId?: number; status?: string; from?: string; to?: string; page?: number; size?: number }): Promise<Page<Attendance>> => {
    const { data } = await apiClient.get<Page<Attendance>>('/api/attendance', { params });
    return data;
  },

  /** GET /api/attendance/student/{studentId} - student attendance history (authorized). */
  byStudent: async (studentId: number, from?: string, to?: string, page = 0, size = 20): Promise<Page<Attendance>> => {
    const { data } = await apiClient.get<Page<Attendance>>('/api/attendance/student/' + studentId, {
      params: { from: from ?? undefined, to: to ?? undefined, page, size },
    });
    return data;
  },

  /** PATCH /api/attendance/{id} - partial update (status + remarks). */
  patch: async (id: number, request: { status: AttendanceStatusValue; remarks?: string | null }): Promise<Attendance> => {
    const { data } = await apiClient.patch<Attendance>(`/api/attendance/${id}`, request);
    return data;
  },
};



