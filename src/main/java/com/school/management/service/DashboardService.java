package com.school.management.service;

import com.school.management.dto.DashboardStatsResponse;
import com.school.management.entity.AttendanceStatus;
import com.school.management.repository.AttendanceRepository;
import com.school.management.repository.SchoolClassRepository;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.TeacherRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class DashboardService {

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final SectionRepository sectionRepository;
    private final AttendanceRepository attendanceRepository;

    public DashboardService(StudentRepository studentRepository,
                            TeacherRepository teacherRepository,
                            SchoolClassRepository schoolClassRepository,
                            SectionRepository sectionRepository,
                            AttendanceRepository attendanceRepository) {
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.sectionRepository = sectionRepository;
        this.attendanceRepository = attendanceRepository;
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getAdminStats() {
        LocalDate today = LocalDate.now();
        long present = attendanceRepository.countByAttendanceDateAndStatus(today, AttendanceStatus.PRESENT);
        long absent = attendanceRepository.countByAttendanceDateAndStatus(today, AttendanceStatus.ABSENT);
        long late = attendanceRepository.countByAttendanceDateAndStatus(today, AttendanceStatus.LATE);
        long halfDay = attendanceRepository.countByAttendanceDateAndStatus(today, AttendanceStatus.HALF_DAY);
        long totalMarked = attendanceRepository.countByAttendanceDate(today);
        double pct = totalMarked == 0 ? 0.0 : Math.round((100.0 * (present + late + 0.5 * halfDay) / totalMarked) * 100.0) / 100.0;

        List<DashboardStatsResponse.RecentRegistrationResponse> recentStudents = studentRepository
                .findTop5ByOrderByCreatedAtDesc()
                .stream()
                .map(s -> new DashboardStatsResponse.RecentRegistrationResponse(
                        s.getId(),
                        join(s.getFirstName(), s.getLastName()),
                        s.getAdmissionNumber(),
                        s.getCreatedAt() == null ? null : s.getCreatedAt().toString()))
                .toList();

        List<DashboardStatsResponse.RecentRegistrationResponse> recentTeachers = teacherRepository
                .findTop5ByOrderByCreatedAtDesc()
                .stream()
                .map(t -> new DashboardStatsResponse.RecentRegistrationResponse(
                        t.getId(),
                        join(t.getFirstName(), t.getLastName()),
                        t.getEmployeeId(),
                        t.getCreatedAt() == null ? null : t.getCreatedAt().toString()))
                .toList();

        return new DashboardStatsResponse(
                studentRepository.count(),
                teacherRepository.count(),
                schoolClassRepository.count(),
                sectionRepository.count(),
                present,
                absent,
                late,
                pct,
                recentStudents,
                recentTeachers
        );
    }

    private String join(String first, String last) {
        if (first == null && last == null) return "";
        if (last == null || last.isBlank()) return first;
        if (first == null) return last;
        return first + " " + last;
    }
}
