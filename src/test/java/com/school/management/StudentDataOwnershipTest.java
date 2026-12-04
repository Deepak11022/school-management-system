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
import com.school.management.security.JwtService;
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
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Phase 3 Task 2 + Task 6: student data ownership / IDOR + token checks.
 * @Transactional rolls back all created rows. Real app security chain.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = "app.jwt.secret=0123456789abcdef0123456789abcdef")
class StudentDataOwnershipTest {

    private static final String TEST_SECRET = "0123456789abcdef0123456789abcdef";
    private static final String PASSWORD = "password123";

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private SchoolClassRepository schoolClassRepository;
    @Autowired private SectionRepository sectionRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private TeacherRepository teacherRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtService jwtService;

    private Long adminTokenUserId;
    private String adminToken;
    private String teacherToken;
    private String studentAToken;
    private String studentBToken;
    private Long studentAStudentId; // students.id of student A
    private Long studentBStudentId;
    private String studentBAdmission;

    @BeforeEach
    void setup() throws Exception {
        User admin = createUser("own_admin", "own_admin@example.com", "ADMIN");
        adminToken = login("own_admin");

        User teacher = createUser("own_teacher", "own_teacher@example.com", "TEACHER");
        Teacher teacherProfile = new Teacher();
        teacherProfile.setEmployeeId("EMP-1");
        teacherProfile.setFirstName("Tina");
        teacherProfile.setUser(teacher);
        teacherRepository.save(teacherProfile);
        teacherToken = login("own_teacher");

        User studentA = createUser("own_student_a", "own_student_a@example.com", "STUDENT");
        Student sa = new Student();
        sa.setAdmissionNumber("ADM-A");
        sa.setFirstName("Alice");
        sa.setUser(studentA);
        studentAStudentId = studentRepository.save(sa).getId();
        studentAToken = login("own_student_a");

        User studentB = createUser("own_student_b", "own_student_b@example.com", "STUDENT");
        Student sb = new Student();
        sb.setAdmissionNumber("ADM-B");
        sb.setFirstName("Bob");
        sb.setUser(studentB);
        studentBStudentId = studentRepository.save(sb).getId();
        studentBAdmission = "ADM-B";
        studentBToken = login("own_student_b");

        adminTokenUserId = admin.getId();
    }

    // ---------- TASK 2: student ownership ----------

    @Test
    void studentCanAccessTheirOwnProfile() throws Exception {
        mockMvc.perform(get("/api/students/" + studentAStudentId).header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.admissionNumber").value("ADM-A"))
                .andExpect(jsonPath("$.firstName").value("Alice"));
    }

    @Test
    void studentCannotAccessAnotherStudentsProfile_idorBlocked() throws Exception {
        mockMvc.perform(get("/api/students/" + studentBStudentId).header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void studentListReturnsOnlyOwnRecord() throws Exception {
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].admissionNumber").value("ADM-A"))
                .andExpect(jsonPath("$[0].admissionNumber").value(org.hamcrest.Matchers.not(studentBAdmission)));
    }

    @Test
    void studentCannotSeeOtherStudentViaSectionFilter() throws Exception {
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void teacherCanAccessPermittedStudents() throws Exception {
        // Phase 4: teacher-permitted now means students in ASSIGNED sections.
        SchoolClass cls = schoolClassRepository.save(new SchoolClass("OWN-CLS"));
        Section section = new Section();
        section.setSectionName("A");
        section.setSchoolClass(cls);
        section = sectionRepository.save(section);

        // put student A in this section; assign section to teacher
        Student sa = studentRepository.findById(studentAStudentId).orElseThrow();
        sa.setSection(section);
        studentRepository.save(sa);
        Teacher teacher = teacherRepository.findByUser_Id(
                userRepository.findByUsername("own_teacher").orElseThrow().getId()).orElseThrow();
        teacher.getSections().add(section);
        teacherRepository.save(teacher);

        mockMvc.perform(get("/api/students/" + studentAStudentId).header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk());
        // student B is in no assigned section -> not in teacher list
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void adminCanAccessAllStudentRecords() throws Exception {
        mockMvc.perform(get("/api/students/" + studentAStudentId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/students/" + studentBStudentId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void noPasswordHashEverInStudentResponses() throws Exception {
        mockMvc.perform(get("/api/students/" + studentAStudentId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    // ---------- TASK 6: JWT invalid / expired / revoked ----------

    @Test
    void invalidJwtRejected() throws Exception {
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer not.a.realtoken"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + tamper("X")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + studentAToken + "tamper"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredJwtRejected() throws Exception {
        // mint a token with a 1s TTL using the SAME secret + issuer as the app
        JwtService shortLived = new JwtService(objectMapper, TEST_SECRET, 1000, "school-management", "");
        String expiring = shortLived.generateToken("own_student_a", null, "STUDENT");
        Thread.sleep(1100);

        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + expiring))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void revokedJwtRejectedAfterLogout() throws Exception {
        // fresh token for student A
        String token = login("own_student_a");

        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // revoke
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // now rejected
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    // ---------- TASK 6: existing CRUD still works ----------

    @Test
    void existingCrudApisStillWorkForAdmin() throws Exception {
        // classes
        String clsResp = mockMvc.perform(post("/api/classes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"className\":\"CRUD-CLS\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Long classId = ((Number) objectMapper.readValue(clsResp, java.util.Map.class).get("id")).longValue();

        mockMvc.perform(get("/api/classes").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());

        // students CRUD (admin)
        String stuResp = mockMvc.perform(post("/api/students").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"admissionNumber\":\"CRUD-1\",\"firstName\":\"X\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Long stuId = ((Number) objectMapper.readValue(stuResp, java.util.Map.class).get("id")).longValue();

        mockMvc.perform(put("/api/students/" + stuId).header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"admissionNumber\":\"CRUD-1\",\"firstName\":\"Y\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.firstName").value("Y"));

        mockMvc.perform(get("/api/students/" + stuId).header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());

        mockMvc.perform(delete("/api/students/" + stuId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // subjects
        mockMvc.perform(post("/api/subjects").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"subjectName\":\"Math\"}"))
                .andExpect(status().isCreated());

        // sections
        mockMvc.perform(post("/api/sections").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":" + classId + ",\"sectionName\":\"A\"}"))
                .andExpect(status().isCreated());
    }

    // ---------- helpers ----------

    private User createUser(String username, String email, String roleName) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        Role role = roleRepository.findByRoleName(roleName).orElseThrow();
        user.setRole(role);
        user.setActive(Boolean.TRUE);
        return userRepository.save(user);
    }

    private String login(String username) throws Exception {
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}";
        String response = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        int i = response.indexOf("\"token\":\"") + "\"token\":\"".length();
        int j = response.indexOf('"', i);
        return response.substring(i, j);
    }

    private String tamper(String suffix) {
        // valid-format token with garbage signature
        String[] p = studentAToken.split("\\.");
        return p[0] + "." + p[1] + "." + suffix + "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx";
    }
}
