package com.school.management;

import com.school.management.entity.Role;
import com.school.management.entity.SchoolClass;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.entity.Subject;
import com.school.management.entity.User;
import com.school.management.repository.RoleRepository;
import com.school.management.repository.SchoolClassRepository;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.SubjectRepository;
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
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Phase 4 Teacher Management tests. Real app security + seeded MySQL;
 * @Transactional rolls back all created rows.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = "app.jwt.secret=0123456789abcdef0123456789abcdef")
class TeacherManagementTest {

    private static final String PASSWORD = "password123";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private SchoolClassRepository schoolClassRepository;
    @Autowired private SectionRepository sectionRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private StudentRepository studentRepository;

    private String adminToken;
    private String studentToken;
    private Long sectionAId;
    private Long sectionBId;
    private Long subjectMathId;
    private Long subjectScienceId;
    private Long studentInAId;
    private Long studentInBId;

    @BeforeEach
    void setup() throws Exception {
        createUser("tm_admin", "tm_admin@example.com", "ADMIN");
        adminToken = login("tm_admin");
        createUser("tm_student", "tm_student@example.com", "STUDENT");
        studentToken = login("tm_student");

        SchoolClass cls = schoolClassRepository.save(new SchoolClass("TM-CLS"));
        sectionAId = section(cls, "A").getId();
        sectionBId = section(cls, "B").getId();
        subjectMathId = subjectRepository.save(new Subject("Math", "MATH")).getId();
        subjectScienceId = subjectRepository.save(new Subject("Science", "SCI")).getId();

        studentInAId = student("ADM-A", "Ann", sectionAId).getId();
        studentInBId = student("ADM-B", "Ben", sectionBId).getId();
    }

    // ---------- TEACHER CREATION + DUPLICATE ----------

    @Test
    void teacherCreation() throws Exception {
        mockMvc.perform(post("/api/teachers").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":\"EMP-1\",\"firstName\":\"Tina\",\"lastName\":\"Teach\",\"email\":\"tina@example.com\",\"phone\":\"123\",\"qualification\":\"PhD\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.employeeId").value("EMP-1"))
                .andExpect(jsonPath("$.firstName").value("Tina"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.role").doesNotExist());
    }

    @Test
    void duplicateTeacherRegistrationRejected() throws Exception {
        String body = "{\"employeeId\":\"EMP-DUP\",\"firstName\":\"A\",\"email\":\"dup@example.com\"}";
        mockMvc.perform(post("/api/teachers").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());

        // duplicate employeeId
        mockMvc.perform(post("/api/teachers").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":\"EMP-DUP\",\"firstName\":\"B\",\"email\":\"other@example.com\"}"))
                .andExpect(status().isConflict());
        // duplicate email
        mockMvc.perform(post("/api/teachers").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":\"EMP-OTHER\",\"firstName\":\"C\",\"email\":\"dup@example.com\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void teacherValidation() throws Exception {
        mockMvc.perform(post("/api/teachers").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":\"\",\"firstName\":\"\",\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Validation failed"));
    }

    // ---------- UPDATE ----------

    @Test
    void teacherUpdate() throws Exception {
        Long id = createTeacher("EMP-UPD", "upd@example.com");
        mockMvc.perform(put("/api/teachers/" + id).header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":\"EMP-UPD\",\"firstName\":\"New\",\"lastName\":\"Name\",\"email\":\"upd@example.com\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.firstName").value("New"))
                .andExpect(jsonPath("$.lastName").value("Name"));
    }

    // ---------- DELETE / DEACTIVATE ----------

    @Test
    void teacherDeletion() throws Exception {
        Long id = createTeacher("EMP-DEL", "del@example.com");
        mockMvc.perform(delete("/api/teachers/" + id).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/teachers/" + id).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void teacherDeactivation() throws Exception {
        Long id = createTeacher("EMP-DEACT", "deact@example.com");
        mockMvc.perform(patch("/api/teachers/" + id + "/deactivate").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        mockMvc.perform(get("/api/teachers/" + id).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        // reactivate
        mockMvc.perform(patch("/api/teachers/" + id + "/activate").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(true));
    }

    // ---------- SECTION + SUBJECT ASSIGNMENT ----------

    @Test
    void sectionAssignment() throws Exception {
        Long id = createTeacher("EMP-SEC", "sec@example.com");
        mockMvc.perform(put("/api/teachers/" + id + "/sections").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sectionIds\":[" + sectionAId + "," + sectionBId + "]}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/teachers/" + id + "/sections").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        // unknown section -> 404
        mockMvc.perform(put("/api/teachers/" + id + "/sections").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"sectionIds\":[999999]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void subjectAssignment() throws Exception {
        Long id = createTeacher("EMP-SUBJ", "subj@example.com");
        mockMvc.perform(put("/api/teachers/" + id + "/subjects").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectIds\":[" + subjectMathId + "," + subjectScienceId + "]}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/teachers/" + id + "/subjects").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(put("/api/teachers/" + id + "/subjects").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"subjectIds\":[999999]}"))
                .andExpect(status().isNotFound());
    }

    // ---------- SECURITY: assigned students + IDOR + admin ----------

    @Test
    void teacherViewingAssignedStudents() throws Exception {
        Long id = createTeacher("EMP-T1", "t1@example.com", "tm_teacher1");
        assignSections(id, sectionAId);
        String token = login("tm_teacher1");

        // student in assigned section A visible
        mockMvc.perform(get("/api/teachers/" + id + "/students").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].admissionNumber").value("ADM-A"));
        // via /api/students too
        mockMvc.perform(get("/api/students/" + studentInAId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void teacherDeniedAccessToUnassignedStudents() throws Exception {
        Long id = createTeacher("EMP-T2", "t2@example.com", "tm_teacher2");
        assignSections(id, sectionAId);
        String token = login("tm_teacher2");

        // student in section B (not assigned) -> 403 IDOR
        mockMvc.perform(get("/api/students/" + studentInBId).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        // list shows only assigned
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        // cannot read another teacher's record (IDOR)
        Long other = createTeacher("EMP-OTHER", "other@example.com");
        mockMvc.perform(get("/api/teachers/" + other).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void teacherViewingOwnProfileAndAssignedOnly() throws Exception {
        Long id = createTeacher("EMP-SELF", "self@example.com", "tm_self");
        assignSections(id, sectionAId);
        assignSubjects(id, subjectMathId);
        String token = login("tm_self");

        mockMvc.perform(get("/api/teachers/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.employeeId").value("EMP-SELF"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mockMvc.perform(get("/api/teachers/" + id + "/sections").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/teachers/" + id + "/subjects").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void onlyAdminCanManageTeachers() throws Exception {
        // student cannot create/update/delete/assign
        String student = studentToken;
        mockMvc.perform(post("/api/teachers").header("Authorization", "Bearer " + student)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"employeeId\":\"X\",\"firstName\":\"X\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/teachers").header("Authorization", "Bearer " + student))
                .andExpect(status().isForbidden());
        // unauthenticated -> 401
        mockMvc.perform(get("/api/teachers")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminAccessAllTeacherRecords() throws Exception {
        createTeacher("EMP-ADM1", "a1@example.com");
        createTeacher("EMP-ADM2", "a2@example.com");
        mockMvc.perform(get("/api/teachers").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));
        // search by employeeId
        mockMvc.perform(get("/api/teachers/search").header("Authorization", "Bearer " + adminToken)
                        .param("employeeId", "EMP-ADM").param("active", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }

    // ---------- STEP 5: JWT + BCrypt + teacher account + no public privileged reg ----------

    @Test
    void teacherLoginUsesBcryptJwtAndNeverExposesPasswordHash() throws Exception {
        // admin creates teacher + linked TEACHER login (BCrypt); password never returned
        String created = mockMvc.perform(post("/api/teachers").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":\"EMP-AUTH\",\"firstName\":\"Auth\",\"email\":\"auth@example.com\",\"username\":\"tm_auth\",\"password\":\"password123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.passwordHash").doesNotExist()).andReturn().getResponse().getContentAsString();
        assertTrue(!created.contains("password123") && !created.contains("passwordHash"));

        // stored password is BCrypt, not plaintext
        String hash = userRepository.findByUsername("tm_auth").orElseThrow().getPasswordHash();
        assertTrue(hash.startsWith("$2"), "password must be BCrypt-hashed");
        assertTrue(passwordEncoder.matches("password123", hash));

        // JWT login as teacher
        String token = login("tm_auth");
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("TEACHER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void publicRegistrationCannotCreateAdminOrTeacher() throws Exception {
        // public reg always STUDENT; injected role ignored
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"pub_x\",\"email\":\"pub_x@example.com\",\"password\":\"password123\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("STUDENT"));
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"pub_y\",\"email\":\"pub_y@example.com\",\"password\":\"password123\",\"role\":\"TEACHER\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void teacherSeesOnlyAssignedSectionsAndSubjects() throws Exception {
        Long id = createTeacher("EMP-SCOPE", "scope@example.com", "tm_scope");
        assignSections(id, sectionAId);
        assignSubjects(id, subjectMathId);
        String token = login("tm_scope");

        // /api/sections filtered to assigned only
        mockMvc.perform(get("/api/sections").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(sectionAId));
        // unassigned section -> 403
        mockMvc.perform(get("/api/sections/" + sectionBId).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        // assigned section -> 200
        mockMvc.perform(get("/api/sections/" + sectionAId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // /api/subjects filtered to assigned only
        mockMvc.perform(get("/api/subjects").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(subjectMathId));
        // unassigned subject -> 403
        mockMvc.perform(get("/api/subjects/" + subjectScienceId).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/subjects/" + subjectMathId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void invalidJwtRejected() throws Exception {
        Long id = createTeacher("EMP-J", "j@example.com", "tm_jwt");
        assignSections(id, sectionAId);
        mockMvc.perform(get("/api/teachers/" + id + "/students").header("Authorization", "Bearer not.a.realtoken"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/teachers/" + id + "/students")).andExpect(status().isUnauthorized());
    }

    // ---------- existing Student APIs still work ----------

    @Test
    void existingStudentApisStillWork() throws Exception {
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/students/" + studentInAId).header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(post("/api/students").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"admissionNumber\":\"ADM-NEW\",\"firstName\":\"Z\"}"))
                .andExpect(status().isCreated());
        // own student still own-only
        User me = userRepository.findByUsername("tm_student").orElseThrow();
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + studentToken)).andExpect(status().isOk());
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

    private Section section(SchoolClass cls, String name) {
        Section s = new Section();
        s.setSectionName(name);
        s.setSchoolClass(cls);
        return sectionRepository.save(s);
    }

    private Student student(String admission, String firstName, Long sectionId) {
        Student s = new Student();
        s.setAdmissionNumber(admission);
        s.setFirstName(firstName);
        s.setSection(sectionRepository.findById(sectionId).orElseThrow());
        return studentRepository.save(s);
    }

    private Long createTeacher(String employeeId, String email) throws Exception {
        String resp = mockMvc.perform(post("/api/teachers").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":\"" + employeeId + "\",\"firstName\":\"T\",\"email\":\"" + email + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return idOf(resp);
    }

    private Long createTeacher(String employeeId, String email, String loginUsername) throws Exception {
        String resp = mockMvc.perform(post("/api/teachers").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":\"" + employeeId + "\",\"firstName\":\"T\",\"email\":\"" + email
                                + "\",\"username\":\"" + loginUsername + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return idOf(resp);
    }

    private void assignSections(Long teacherId, Long... sectionIds) throws Exception {
        StringBuilder sb = new StringBuilder("{\"sectionIds\":[");
        for (int i = 0; i < sectionIds.length; i++) { if (i > 0) sb.append(','); sb.append(sectionIds[i]); }
        sb.append("]}");
        mockMvc.perform(put("/api/teachers/" + teacherId + "/sections").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(sb.toString())).andExpect(status().isOk());
    }

    private void assignSubjects(Long teacherId, Long subjectId) throws Exception {
        mockMvc.perform(put("/api/teachers/" + teacherId + "/subjects").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"subjectIds\":[" + subjectId + "]}"))
                .andExpect(status().isOk());
    }

    private String login(String username) throws Exception {
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}";
        String response = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        int i = response.indexOf("\"token\":\"") + "\"token\":\"".length();
        int j = response.indexOf('"', i);
        return response.substring(i, j);
    }

    @SuppressWarnings("unchecked")
    private Long idOf(String json) throws Exception {
        return ((Number) ((Map<String, Object>) objectMapper.readValue(json, Map.class)).get("id")).longValue();
    }
}
