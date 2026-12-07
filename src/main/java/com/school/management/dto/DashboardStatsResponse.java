package com.school.management.dto;

import java.util.List;

public record DashboardStatsResponse(
        long totalStudents,
        long totalTeachers,
        long totalClasses,
        long totalSections,
        long presentToday,
        long absentToday,
        long lateToday,
        double attendancePercentageToday,
        List<RecentRegistrationResponse> recentStudents,
        List<RecentRegistrationResponse> recentTeachers
) {
    public record RecentRegistrationResponse(Long id, String name, String detail, String createdAt) {}
}
