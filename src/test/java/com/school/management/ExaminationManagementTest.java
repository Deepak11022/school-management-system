package com.school.management;

import com.school.management.entity.AcademicYear;
import com.school.management.entity.Role;
import com.school.management.entity.SchoolClass;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.entity.Subject;
import com.school.management.entity.Teacher;
import com.school.management.entity.User;
import com.school.management.repository.AcademicYearRepository;
import com.school.management.repository.RoleRepository;
import com.school.management.repository.SchoolClassRepository;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.SubjectRepository;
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
import java.time.LocalTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = "app.jwt.secret=0123456789abcdef0123456789abcdef")
class ExaminationManagementTest {

    private static final String PW = "password123";
    private static final LocalDate TODAY = LocalDate.now();

    @Autowired private MockMvc mockMvc;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private SchoolClassRepository schoolClassRepository;
    @Autowired private SectionRepository sectionRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private TeacherRepository teacherRepository;
    @Autowired private AcademicYearRepository academicYearRepository;

    private String adminToken, teacherToken, otherTeacherToken, studentToken, otherStudentToken;
    private Long classId, sectionId, subjectId, studentId, otherStudentId, yearId, examId, examSubjectId;

    @BeforeEach
    void setup() throws Exception {
        createUser("ex_admin", "ADMIN");
        adminToken = login("ex_admin");
        createUser("ex_teacher", "TEACHER");
        teacherToken = login("ex_teacher");
        createUser("ex_teacher2", "TEACHER");
        otherTeacherToken = login("ex_teacher2");

        SchoolClass cls = schoolClassRepository.save(new SchoolClass("EX-CLS"));
        classId = cls.getId();
        Section sec = new Section(); sec.setSectionName("A"); sec.setSchoolClass(cls);
        sectionId = sectionRepository.save(sec).getId();

        Subject subj = subjectRepository.save(new Subject("Math", "MATH"));
        subjectId = subj.getId();

        studentId = student("EX-1", "Ann", sectionId, "ex_stu").getId();
        studentToken = login("ex_stu");
        otherStudentId = student("EX-2", "Ben", sectionId, "ex_stu2").getId();
        otherStudentToken = login("ex_stu2");

        AcademicYear y = new AcademicYear();
        y.setLabel("2026-2027"); y.setStartDate(LocalDate.of(2026, 4, 1)); y.setEndDate(LocalDate.of(2027, 3, 31));
        yearId = academicYearRepository.save(y).getId();

        // teacher assigned to this section + subject; second teacher unassigned
        User tu = userRepository.findByUsername("ex_teacher").orElseThrow();
        Teacher t = new Teacher(); t.setEmployeeId("EX-EMP"); t.setFirstName("T"); t.setUser(tu); t.setActive(Boolean.TRUE);
        t.getSections().add(sectionRepository.findById(sectionId).orElseThrow());
        t.getSubjects().add(subjectRepository.findById(subjectId).orElseThrow());
        teacherRepository.save(t);
        User tu2 = userRepository.findByUsername("ex_teacher2").orElseThrow();
        Teacher t2 = new Teacher(); t2.setEmployeeId("EX-EMP2"); t2.setFirstName("T2"); t2.setUser(tu2); t2.setActive(Boolean.TRUE);
        teacherRepository.save(t2);
    }

    private Long createExam() throws Exception {
        String resp = mockMvc.perform(post("/api/exams").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Mid Term\",\"code\":\"MID1\",\"examType\":\"MID_TERM\",\"academicYearId\":" + yearId
                                + ",\"classId\":" + classId + ",\"sectionId\":" + sectionId + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return jsonId(resp);
    }

    private Long createExamSubject(Long examId) throws Exception {
        String resp = mockMvc.perform(post("/api/exams/" + examId + "/subjects")
                        .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + subjectId + ",\"examDate\":\"" + TODAY
                                + "\",\"startTime\":\"09:00:00\",\"endTime\":\"11:00:00\",\"durationMinutes\":120"
                                + ",\"maxMarks\":100,\"passMarks\":35}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return jsonId(resp);
    }

    private void mark(Long examSubjectId, Long studentId, String marks, String token) throws Exception {
        mockMvc.perform(post("/api/marks/bulk").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examSubjectId\":" + examSubjectId + ",\"entries\":[{\"studentId\":" + studentId + "," + marks + "}]}"));
    }

    @Test
    void adminCreatesExamSubjectRosterMarksPublishesAndStudentReadsResult() throws Exception {
        examId = createExam();
        examSubjectId = createExamSubject(examId);
        mockMvc.perform(post("/api/exams/" + examId + "/roster").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(post("/api/marks/bulk").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examSubjectId\":" + examSubjectId + ",\"entries\":["
                                + "{\"studentId\":" + studentId + ",\"marksObtained\":80},"
                                + "{\"studentId\":" + otherStudentId + ",\"marksObtained\":30}]}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.length()").value(2));
        // student sees nothing before publish
        mockMvc.perform(get("/api/results/me").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(post("/api/exams/" + examId + "/publish").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
        mockMvc.perform(get("/api/results/me").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].passed").value(true))
                .andExpect(jsonPath("$[0].percentage").value(80.0));
        mockMvc.perform(get("/api/results/report-card/" + studentId).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.studentId").value(studentId));
        mockMvc.perform(get("/api/examination-reports/exam/" + examId + "/summary").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.studentCount").value(2));
    }

    @Test
    void duplicateExamCodeAndSubjectAndOverlapRejected() throws Exception {
        examId = createExam();
        mockMvc.perform(post("/api/exams").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"code\":\"MID1\",\"examType\":\"FINAL\",\"academicYearId\":" + yearId + ",\"classId\":" + classId + "}"))
                .andExpect(status().isConflict());
        examSubjectId = createExamSubject(examId);
        mockMvc.perform(post("/api/exams/" + examId + "/subjects").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + subjectId + ",\"examDate\":\"" + TODAY + "\",\"startTime\":\"12:00:00\",\"endTime\":\"13:00:00\",\"durationMinutes\":60,\"maxMarks\":50,\"passMarks\":20}"))
                .andExpect(status().isConflict());
        // overlap on another exam, same class/section/time
        Long exam2 = createExamWithCode("MID2");
        mockMvc.perform(post("/api/exams/" + exam2 + "/subjects").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectId\":" + subjectId + ",\"examDate\":\"" + TODAY + "\",\"startTime\":\"10:00:00\",\"endTime\":\"11:00:00\",\"durationMinutes\":60,\"maxMarks\":100,\"passMarks\":35}"))
                .andExpect(status().isConflict());
    }

    private Long createExamWithCode(String code) throws Exception {
        String resp = mockMvc.perform(post("/api/exams").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"code\":\"" + code + "\",\"examType\":\"FINAL\",\"academicYearId\":" + yearId + ",\"classId\":" + classId + ",\"sectionId\":" + sectionId + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return jsonId(resp);
    }

    @Test
    void teacherCanEnterMarksOnlyForAssignedSectionAndSubject() throws Exception {
        examId = createExam(); examSubjectId = createExamSubject(examId);
        mockMvc.perform(post("/api/exams/" + examId + "/roster").header("Authorization", "Bearer " + adminToken));
        mockMvc.perform(post("/api/marks/bulk").header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examSubjectId\":" + examSubjectId + ",\"entries\":[{\"studentId\":" + studentId + ",\"marksObtained\":70}]}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/marks/bulk").header("Authorization", "Bearer " + otherTeacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examSubjectId\":" + examSubjectId + ",\"entries\":[{\"studentId\":" + studentId + ",\"marksObtained\":70}]}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentCannotMarkAndCannotViewAnotherStudentsResults() throws Exception {
        examId = createExam(); examSubjectId = createExamSubject(examId);
        mockMvc.perform(post("/api/marks/bulk").header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examSubjectId\":" + examSubjectId + ",\"entries\":[{\"studentId\":" + studentId + ",\"marksObtained\":70}]}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/results/student/" + otherStudentId).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/exams").header("Authorization", "Bearer " + studentToken)).andExpect(status().isOk());
    }

    @Test
    void marksValidationRejectsOverMaxAbsentWithMarksAndNegative() throws Exception {
        examId = createExam(); examSubjectId = createExamSubject(examId);
        mockMvc.perform(post("/api/exams/" + examId + "/roster").header("Authorization", "Bearer " + adminToken));
        mockMvc.perform(post("/api/marks/bulk").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examSubjectId\":" + examSubjectId + ",\"entries\":[{\"studentId\":" + studentId + ",\"marksObtained\":101}]}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/marks/bulk").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examSubjectId\":" + examSubjectId + ",\"entries\":[{\"studentId\":" + studentId + ",\"isAbsent\":true,\"marksObtained\":0}]}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/marks/bulk").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examSubjectId\":" + examSubjectId + ",\"entries\":[{\"studentId\":" + studentId + ",\"marksObtained\":-1}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void publishedExamCannotBeEditedOrHaveMarksChanged() throws Exception {
        examId = createExam(); examSubjectId = createExamSubject(examId);
        mockMvc.perform(post("/api/exams/" + examId + "/roster").header("Authorization", "Bearer " + adminToken));
        mark(examSubjectId, studentId, "\"marksObtained\":60", adminToken);
        mockMvc.perform(post("/api/exams/" + examId + "/publish").header("Authorization", "Bearer " + adminToken));
        mockMvc.perform(put("/api/exams/" + examId).header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"code\":\"MID1\",\"examType\":\"FINAL\",\"academicYearId\":" + yearId + ",\"classId\":" + classId + "}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/marks/bulk").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examSubjectId\":" + examSubjectId + ",\"entries\":[{\"studentId\":" + studentId + ",\"marksObtained\":99}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void gradeAndPassFailCalculationUsesApprovedPolicy() throws Exception {
        examId = createExam(); examSubjectId = createExamSubject(examId);
        mockMvc.perform(post("/api/exams/" + examId + "/roster").header("Authorization", "Bearer " + adminToken));
        mark(examSubjectId, studentId, "\"marksObtained\":35", adminToken);
        mark(examSubjectId, otherStudentId, "\"isAbsent\":true", adminToken);
        mockMvc.perform(post("/api/exams/" + examId + "/publish").header("Authorization", "Bearer " + adminToken));
        mockMvc.perform(get("/api/results/exam/" + examId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/results/me").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].grade").value("F"))
                .andExpect(jsonPath("$[0].passed").value(true));
    }

    @Test
    void unauthorizedAndExistingModules() throws Exception {
        mockMvc.perform(get("/api/exams")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/teachers").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/sections").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/subjects").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/attendance").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
    }

    // ---------- helpers ----------
    private Long jsonId(String json) {
        int i = json.indexOf("\"id\":") + 5;
        int j = json.indexOf(',', i);
        if (j < 0) j = json.indexOf('}', i);
        return Long.parseLong(json.substring(i, j).trim());
    }

    private User createUser(String username, String roleName) {
        User u = new User(); u.setUsername(username); u.setEmail(username + "@example.com");
        u.setPasswordHash(passwordEncoder.encode(PW)); u.setRole(roleRepository.findByRoleName(roleName).orElseThrow()); u.setActive(Boolean.TRUE);
        return userRepository.save(u);
    }

    private Student student(String admission, String firstName, Long sectionId, String username) {
        User user = createUser(username, "STUDENT");
        Student s = new Student(); s.setAdmissionNumber(admission); s.setFirstName(firstName);
        s.setSection(sectionRepository.findById(sectionId).orElseThrow()); s.setUser(user);
        return studentRepository.save(s);
    }

    private String login(String username) throws Exception {
        String response = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PW + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        int i = response.indexOf("\"token\":\"") + "\"token\":\"".length();
        int j = response.indexOf('"', i);
        return response.substring(i, j);
    }
}
