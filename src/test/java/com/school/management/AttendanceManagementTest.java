package com.school.management;

import com.school.management.entity.Role;
import com.school.management.entity.SchoolClass;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.entity.Teacher;
import com.school.management.entity.User;
import com.school.management.repository.RoleRepository;
import com.school.management.repository.SchoolClassRepository;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.TeacherRepository;
import com.school.management.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = "app.jwt.secret=0123456789abcdef0123456789abcdef")
class AttendanceManagementTest {

    private static final String PW = "password123";
    private static final LocalDate TODAY = LocalDate.now();

    @Autowired private MockMvc mockMvc;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private SchoolClassRepository schoolClassRepository;
    @Autowired private SectionRepository sectionRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private TeacherRepository teacherRepository;

    private String adminToken;
    private String teacherToken;
    private String otherTeacherToken;
    private String studentToken;
    private String otherStudentToken;
    private Long sectionA;
    private Long sectionB;
    private Long studentA;
    private Long studentB;
    private Long teacherId;

    @BeforeEach
    void setup() throws Exception {
        createUser("att_admin", "ADMIN");
        adminToken = login("att_admin");

        SchoolClass cls = schoolClassRepository.save(new SchoolClass("ATT-CLS"));
        sectionA = section(cls, "A");
        sectionB = section(cls, "B");

        studentA = student("ATT-A", "Ann", sectionA, "att_stu_a");
        studentB = student("ATT-B", "Ben", sectionB, "att_stu_b");
        studentToken = login("att_stu_a");
        otherStudentToken = login("att_stu_b");

        // teacher assigned to section A
        User teacherUser = createUser("att_teacher", "TEACHER");
        Teacher t = new Teacher();
        t.setEmployeeId("ATT-EMP");
        t.setFirstName("Tina");
        t.setUser(teacherUser);
        t.setActive(Boolean.TRUE);
        t.getSections().add(sectionRepository.findById(sectionA).orElseThrow());
        teacherId = teacherRepository.save(t).getId();
        teacherToken = login("att_teacher");

        // second teacher assigned to NOTHING
        User otherTeacherUser = createUser("att_teacher2", "TEACHER");
        Teacher t2 = new Teacher();
        t2.setEmployeeId("ATT-EMP2");
        t2.setFirstName("Other");
        t2.setUser(otherTeacherUser);
        t2.setActive(Boolean.TRUE);
        teacherRepository.save(t2);
        otherTeacherToken = login("att_teacher2");
    }

    // 1. Admin marks attendance
    @Test
    void adminMarksAttendance() throws Exception {
        mockMvc.perform(post("/api/attendance").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(mark(studentA, sectionA, TODAY, "PRESENT")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PRESENT"))
                .andExpect(jsonPath("$.studentId").value(studentA))
                .andExpect(jsonPath("$.sectionId").value(sectionA))
                .andExpect(jsonPath("$.markedByUsername").value("att_admin"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.version").exists());
    }

    // 2. Teacher marks attendance for assigned section
    @Test
    void teacherMarksAttendanceForAssignedSection() throws Exception {
        mockMvc.perform(post("/api/attendance").header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON).content(mark(studentA, sectionA, TODAY, null)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PRESENT")); // default PRESENT
    }

    // 3. Teacher cannot mark unassigned section
    @Test
    void teacherCannotMarkUnassignedSection() throws Exception {
        mockMvc.perform(post("/api/attendance").header("Authorization", "Bearer " + otherTeacherToken)
                        .contentType(MediaType.APPLICATION_JSON).content(mark(studentA, sectionA, TODAY, "PRESENT")))
                .andExpect(status().isForbidden());
        // also a teacher assigned to A can't mark a student in section B
        mockMvc.perform(post("/api/attendance").header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON).content(mark(studentB, sectionB, TODAY, "PRESENT")))
                .andExpect(status().isForbidden());
    }

    // 4. Student cannot mark attendance
    @Test
    void studentCannotMarkAttendance() throws Exception {
        mockMvc.perform(post("/api/attendance").header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON).content(mark(studentA, sectionA, TODAY, "PRESENT")))
                .andExpect(status().isForbidden());
    }

    // 5. Student can view own attendance
    @Test
    void studentCanViewOwnAttendance() throws Exception {
        markAsAdmin(studentA, sectionA, TODAY, "PRESENT");
        mockMvc.perform(get("/api/attendance/me").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/attendance/student/" + studentA).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/attendance/student/" + studentA + "/summary").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.attendancePercentage").value(100.0));
    }

    // 6. Student cannot view another student's attendance
    @Test
    void studentCannotViewAnotherStudentsAttendance() throws Exception {
        markAsAdmin(studentB, sectionB, TODAY, "PRESENT");
        mockMvc.perform(get("/api/attendance/student/" + studentB).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    // 7. Duplicate attendance returns 409
    @Test
    void duplicateAttendanceReturns409() throws Exception {
        markAsAdmin(studentA, sectionA, TODAY, "PRESENT");
        mockMvc.perform(post("/api/attendance").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(mark(studentA, sectionA, TODAY, "ABSENT")))
                .andExpect(status().isConflict());
    }

    // 8. Future attendance date returns 400
    @Test
    void futureAttendanceDateReturns400() throws Exception {
        mockMvc.perform(post("/api/attendance").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(mark(studentA, sectionA, TODAY.plusDays(1), "PRESENT")))
                .andExpect(status().isBadRequest());
    }

    // 9. Invalid status returns 400
    @Test
    void invalidStatusReturns400() throws Exception {
        String body = "{\"studentId\":" + studentA + ",\"sectionId\":" + sectionA + ",\"attendanceDate\":\"" + TODAY + "\",\"status\":\"BOGUS\"}";
        mockMvc.perform(post("/api/attendance").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
    }

    // 10. Teacher cannot edit records older than seven days
    @Test
    void teacherCannotEditRecordsOlderThanSevenDays() throws Exception {
        Long oldId = markAsAdmin(studentA, sectionA, TODAY.minusDays(8), "PRESENT");
        mockMvc.perform(patch("/api/attendance/" + oldId).header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ABSENT\"}"))
                .andExpect(status().isForbidden());
        // within window ok
        Long recentId = markAsAdmin(studentA, sectionA, TODAY.minusDays(3), "PRESENT");
        mockMvc.perform(patch("/api/attendance/" + recentId).header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"LATE\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("LATE"));
    }

    // 11. Admin can edit older records
    @Test
    void adminCanEditOlderRecords() throws Exception {
        Long oldId = markAsAdmin(studentA, sectionA, TODAY.minusDays(60), "PRESENT");
        mockMvc.perform(patch("/api/attendance/" + oldId).header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"EXCUSED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("EXCUSED"));
    }

    // 12. Admin can delete attendance
    @Test
    void adminCanDeleteAttendance() throws Exception {
        Long id = markAsAdmin(studentA, sectionA, TODAY, "PRESENT");
        mockMvc.perform(delete("/api/attendance/" + id).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/attendance/" + id).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    // 13. Teacher cannot delete attendance
    @Test
    void teacherCannotDeleteAttendance() throws Exception {
        Long id = markAsAdmin(studentA, sectionA, TODAY, "PRESENT");
        mockMvc.perform(delete("/api/attendance/" + id).header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/attendance/" + id).header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
    }

    // 14. Bulk attendance works transactionally
    @Test
    void bulkAttendanceWorksTransactionally() throws Exception {
        // add second student to section A
        student("ATT-A2", "Aaron", sectionA, "att_stu_a2");
        Long a2 = studentRepository.findByAdmissionNumber("ATT-A2").orElseThrow().getId();

        String body = "{\"sectionId\":" + sectionA + ",\"attendanceDate\":\"" + TODAY + "\",\"entries\":["
                + "{\"studentId\":" + studentA + ",\"status\":\"PRESENT\"},"
                + "{\"studentId\":" + a2 + ",\"status\":\"ABSENT\"}]}";
        mockMvc.perform(post("/api/attendance/bulk").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.marked").value(2));

        // duplicate student in same request -> 4xx and nothing saved
        String dupInRequest = "{\"sectionId\":" + sectionA + ",\"attendanceDate\":\"" + TODAY.plusDays(0) + "\",\"entries\":["
                + "{\"studentId\":" + a2 + ",\"status\":\"LATE\"},{\"studentId\":" + a2 + ",\"status\":\"ABSENT\"}]}";
        mockMvc.perform(post("/api/attendance/bulk").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(dupInRequest)).andExpect(status().is4xxClientError());

        // transactional all-or-nothing: one invalid student -> 4xx + NOTHING saved for valid ones
        LocalDate fresh = TODAY; // already has rows today; use a fresh section/date combo
        SchoolClass cls2 = schoolClassRepository.save(new SchoolClass("ATT-CLS2"));
        Long sectionC = section(cls2, "C");
        Long c1 = student("ATT-C1", "C1", sectionC, null);
        String partial = "{\"sectionId\":" + sectionC + ",\"attendanceDate\":\"" + TODAY + "\",\"entries\":["
                + "{\"studentId\":" + c1 + ",\"status\":\"PRESENT\"},"
                + "{\"studentId\":999999,\"status\":\"PRESENT\"}]}"; // unknown student
        mockMvc.perform(post("/api/attendance/bulk").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(partial)).andExpect(status().is4xxClientError());
        // nothing leaked for the valid c1 entry
        mockMvc.perform(get("/api/attendance/section/" + sectionC + "/date/" + TODAY).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    // 15. Status counts + percentage policy
    @Test
    void percentagePolicyAndReporting() throws Exception {
        // student A in section A, 4 days: PRESENT, LATE, HALF_DAY, ABSENT
        markAsAdmin(studentA, sectionA, TODAY.minusDays(3), "PRESENT");
        markAsAdmin(studentA, sectionA, TODAY.minusDays(2), "LATE");
        markAsAdmin(studentA, sectionA, TODAY.minusDays(1), "HALF_DAY");
        markAsAdmin(studentA, sectionA, TODAY, "ABSENT");
        // PRESENT=1+LATE=1+HALF_DAY=0.5=2.5 / 4 = 62.5
        mockMvc.perform(get("/api/attendance/student/" + studentA + "/summary").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.present").value(1)).andExpect(jsonPath("$.late").value(1))
                .andExpect(jsonPath("$.halfDay").value(1)).andExpect(jsonPath("$.absent").value(1))
                .andExpect(jsonPath("$.attendancePercentage").value(62.5));
        // monthly
        mockMvc.perform(get("/api/attendance/student/" + studentA + "/monthly")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("year", String.valueOf(TODAY.getYear())).param("month", String.valueOf(TODAY.getMonthValue())))
                .andExpect(status().isOk());
        // section summary
        mockMvc.perform(get("/api/attendance/section/" + sectionA + "/summary").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.scopeType").value("SECTION"));
        // daily section
        mockMvc.perform(get("/api/attendance/section/" + sectionA + "/date/" + TODAY).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    // 16. Existing modules unaffected + security 401/404
    @Test
    void securityAndExistingModules() throws Exception {
        // unauthenticated -> 401
        mockMvc.perform(get("/api/attendance")).andExpect(status().isUnauthorized());
        // not found -> 404
        mockMvc.perform(get("/api/attendance/999999").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
        // existing Student APIs still work
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        // existing Teacher APIs still work
        mockMvc.perform(get("/api/teachers").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        // existing Section + Subject APIs still work
        mockMvc.perform(get("/api/sections").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/subjects").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
    }

    // ---------- helpers ----------

    private String mark(Long studentId, Long sectionId, LocalDate date, String status) {
        String s = status == null ? "" : ",\"status\":\"" + status + "\"";
        return "{\"studentId\":" + studentId + ",\"sectionId\":" + sectionId + ",\"attendanceDate\":\"" + date + "\"" + s + "}";
    }

    private Long markAsAdmin(Long studentId, Long sectionId, LocalDate date, String status) throws Exception {
        String resp = mockMvc.perform(post("/api/attendance").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(mark(studentId, sectionId, date, status)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int i = resp.indexOf("\"id\":") + 5;
        int j = resp.indexOf(',', i);
        return Long.parseLong(resp.substring(i, j));
    }

    private User createUser(String username, String roleName) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(username + "@example.com");
        u.setPasswordHash(passwordEncoder.encode(PW));
        Role role = roleRepository.findByRoleName(roleName).orElseThrow();
        u.setRole(role);
        u.setActive(Boolean.TRUE);
        return userRepository.save(u);
    }

    private Long section(SchoolClass cls, String name) {
        Section s = new Section();
        s.setSectionName(name);
        s.setSchoolClass(cls);
        return sectionRepository.save(s).getId();
    }

    private Long student(String admission, String firstName, Long sectionId, String username) {
        User user = null;
        if (username != null) {
            user = createUser(username, "STUDENT");
        }
        Student s = new Student();
        s.setAdmissionNumber(admission);
        s.setFirstName(firstName);
        s.setSection(sectionRepository.findById(sectionId).orElseThrow());
        if (user != null) s.setUser(user);
        return studentRepository.save(s).getId();
    }

    private String login(String username) throws Exception {
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + PW + "\"}";
        String response = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        int i = response.indexOf("\"token\":\"") + "\"token\":\"".length();
        int j = response.indexOf('"', i);
        return response.substring(i, j);
    }
}
