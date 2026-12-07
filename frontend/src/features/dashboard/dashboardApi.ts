import { apiClient } from '../../lib/apiClient';

export interface RecentRegistration {
  id: number;
  name: string;
  detail: string;
  createdAt: string | null;
}

export interface DashboardStats {
  totalStudents: number;
  totalTeachers: number;
  totalClasses: number;
  totalSections: number;
  presentToday: number;
  absentToday: number;
  lateToday: number;
  attendancePercentageToday: number;
  recentStudents: RecentRegistration[];
  recentTeachers: RecentRegistration[];
}

export const dashboardApi = {
  getAdminStats: async (): Promise<DashboardStats> => {
    const { data } = await apiClient.get<DashboardStats>('/api/dashboard/admin');
    return data;
  },
};
