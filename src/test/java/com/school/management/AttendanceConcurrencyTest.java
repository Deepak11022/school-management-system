package com.school.management;

import com.school.management.entity.Attendance;
import com.school.management.entity.AttendanceStatus;
import com.school.management.entity.Role;
import com.school.management.entity.SchoolClass;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.repository.AttendanceRepository;
import com.school.management.repository.RoleRepository;
import com.school.management.repository.SchoolClassRepository;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * @Version optimistic locking: concurrent update conflict.
 * (Mapped to HTTP 409 by GlobalExceptionHandler.ObjectOptimisticLockingFailure.)
 * NOT @Transactional at class level; uses separate transactions; cleans up.
 */
@SpringBootTest
class AttendanceConcurrencyTest {

    @Autowired private AttendanceRepository attendanceRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private SectionRepository sectionRepository;
    @Autowired private SchoolClassRepository schoolClassRepository;

    @Test
    void concurrentUpdateConflictIsDetected() {
        SchoolClass cls = schoolClassRepository.save(new SchoolClass("CONC-CLS"));
        Section sec = new Section();
        sec.setSectionName("A");
        sec.setSchoolClass(cls);
        sec = sectionRepository.save(sec);
        Student stu = new Student();
        stu.setAdmissionNumber("CONC-1");
        stu.setFirstName("C");
        stu.setSection(sec);
        stu = studentRepository.save(stu);

        Attendance a = new Attendance();
        a.setStudent(stu);
        a.setSection(sec);
        a.setAttendanceDate(LocalDate.now());
        a.setStatus(AttendanceStatus.PRESENT);
        Long id = attendanceRepository.saveAndFlush(a).getId();

        try {
            // two concurrent reads of same version
            Attendance a1 = attendanceRepository.findWithDetailsById(id).orElseThrow();
            Attendance a2 = attendanceRepository.findWithDetailsById(id).orElseThrow();

            // first writer commits -> bumps version
            a1.setStatus(AttendanceStatus.ABSENT);
            attendanceRepository.saveAndFlush(a1);

            // second writer has stale version -> optimistic lock failure -> 409
            a2.setStatus(AttendanceStatus.LATE);
            assertThrows(ObjectOptimisticLockingFailureException.class,
                    () -> attendanceRepository.saveAndFlush(a2));
        } finally {
            // cleanup (non-transactional test)
            attendanceRepository.findById(id).ifPresent(attendanceRepository::delete);
            studentRepository.findById(stu.getId()).ifPresent(studentRepository::delete);
            sectionRepository.findById(sec.getId()).ifPresent(sectionRepository::delete);
            schoolClassRepository.findById(cls.getId()).ifPresent(schoolClassRepository::delete);
        }
    }
}
