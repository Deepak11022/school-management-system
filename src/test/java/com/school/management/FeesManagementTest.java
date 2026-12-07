package com.school.management;

import com.school.management.entity.Role;
import com.school.management.entity.SchoolClass;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.entity.User;
import com.school.management.repository.RoleRepository;
import com.school.management.repository.SchoolClassRepository;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = "app.jwt.secret=0123456789abcdef0123456789abcdef")
class FeesManagementTest {

    private static final String PW = "password123";
    private static final LocalDate TODAY = LocalDate.now();

    @Autowired private MockMvc mockMvc;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private SchoolClassRepository schoolClassRepository;
    @Autowired private SectionRepository sectionRepository;
    @Autowired private StudentRepository studentRepository;

    private String adminToken;
    private String teacherToken;
    private String studentToken;
    private String otherStudentToken;
    private Long sectionId;
    private Long studentId;
    private Long otherStudentId;

    @BeforeEach
    void setup() throws Exception {
        createUser("fee_admin", "ADMIN");
        adminToken = login("fee_admin");
        createUser("fee_teacher", "TEACHER");
        teacherToken = login("fee_teacher");

        SchoolClass cls = schoolClassRepository.save(new SchoolClass("FEE-CLS"));
        Section sec = new Section(); sec.setSectionName("A"); sec.setSchoolClass(cls);
        sectionId = sectionRepository.save(sec).getId();

        studentId = student("FEE-1", "Ann", sectionId, "fee_stu_a").getId();
        studentToken = login("fee_stu_a");
        otherStudentId = student("FEE-2", "Ben", sectionId, "fee_stu_b").getId();
        otherStudentToken = login("fee_stu_b");
    }

    private Long createStructure() throws Exception {
        String resp = mockMvc.perform(post("/api/fee-structures").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Tuition\",\"feeType\":\"TUITION\",\"amountMinorUnits\":100000,\"currency\":\"INR\",\"frequency\":\"ONE_TIME\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int i = resp.indexOf("\"id\":") + 5; int j = resp.indexOf(',', i);
        return Long.parseLong(resp.substring(i, j));
    }

    private Long assign(Long structureId, Long studentId, long amount, String period, String dueDate) throws Exception {
        String resp = mockMvc.perform(post("/api/fee-assignments").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + studentId + ",\"feeStructureId\":" + structureId + ",\"period\":\"" + period
                                + "\",\"assignedAmountMinorUnits\":" + amount + ",\"dueDate\":\"" + dueDate + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int i = resp.indexOf("\"id\":") + 5; int j = resp.indexOf(',', i);
        return Long.parseLong(resp.substring(i, j));
    }

    private void pay(Long assignmentId, long amount, String idem) throws Exception {
        mockMvc.perform(post("/api/payments").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"feeAssignmentId\":" + assignmentId + ",\"amountMinorUnits\":" + amount + ",\"paidOn\":\"" + TODAY
                        + "\",\"method\":\"CASH\",\"idempotencyKey\":\"" + idem + "\"}")).andExpect(status().isCreated());
    }

    // ---------- fee structure + assignment ----------

    @Test
    void adminCreatesFeeStructure() throws Exception {
        mockMvc.perform(post("/api/fee-structures").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Tuition\",\"feeType\":\"TUITION\",\"amountMinorUnits\":100000,\"currency\":\"INR\",\"frequency\":\"ONE_TIME\",\"schoolClassId\":null}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.amountMinorUnits").value(100000))
                .andExpect(jsonPath("$.currency").value("INR")).andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void duplicateAssignmentReturns409() throws Exception {
        Long s = createStructure();
        assign(s, studentId, 100000, "ONE_TIME", TODAY.toString());
        mockMvc.perform(post("/api/fee-assignments").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + studentId + ",\"feeStructureId\":" + s + ",\"period\":\"ONE_TIME\",\"assignedAmountMinorUnits\":100000,\"dueDate\":\"" + TODAY + "\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidPeriodReturns400() throws Exception {
        Long s = createStructure();
        mockMvc.perform(post("/api/fee-assignments").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + studentId + ",\"feeStructureId\":" + s + ",\"period\":\"BOGUS\",\"assignedAmountMinorUnits\":100000,\"dueDate\":\"" + TODAY + "\"}"))
                .andExpect(status().isBadRequest());
    }

    // ---------- payments ----------

    @Test
    void fullPaymentMarksPaidAndIssuesReceipt() throws Exception {
        Long a = assign(createStructure(), studentId, 100000, "ONE_TIME", TODAY.toString());
        String resp = mockMvc.perform(post("/api/payments").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feeAssignmentId\":" + a + ",\"amountMinorUnits\":100000,\"paidOn\":\"" + TODAY + "\",\"method\":\"CASH\",\"idempotencyKey\":\"k1\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int i = resp.indexOf("\"id\":") + 5; int j = resp.indexOf(',', i);
        Long payId = Long.parseLong(resp.substring(i, j));
        // ledger balance 0 PAID
        mockMvc.perform(get("/api/fees/assignment/" + a + "/ledger").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.balanceMinorUnits").value(0))
                .andExpect(jsonPath("$.status").value("PAID"));
        // receipt
        mockMvc.perform(get("/api/receipts/payment/" + payId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.receiptNumber").exists())
                .andExpect(jsonPath("$.paymentId").value(payId)).andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void partialPaymentsAccumulate() throws Exception {
        Long a = assign(createStructure(), studentId, 100000, "ONE_TIME", TODAY.toString());
        pay(a, 40000, "p1");
        pay(a, 30000, "p2");
        mockMvc.perform(get("/api/fees/assignment/" + a + "/ledger").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.collectedMinorUnits").value(70000))
                .andExpect(jsonPath("$.balanceMinorUnits").value(30000)).andExpect(jsonPath("$.status").value("PARTIAL"));
    }

    @Test
    void duplicatePaymentIdempotencyReturns409() throws Exception {
        Long a = assign(createStructure(), studentId, 100000, "ONE_TIME", TODAY.toString());
        pay(a, 40000, "same-key");
        mockMvc.perform(post("/api/payments").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feeAssignmentId\":" + a + ",\"amountMinorUnits\":40000,\"paidOn\":\"" + TODAY + "\",\"method\":\"CASH\",\"idempotencyKey\":\"same-key\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void overpaymentReturns409() throws Exception {
        Long a = assign(createStructure(), studentId, 100000, "ONE_TIME", TODAY.toString());
        mockMvc.perform(post("/api/payments").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feeAssignmentId\":" + a + ",\"amountMinorUnits\":100001,\"paidOn\":\"" + TODAY + "\",\"method\":\"CASH\",\"idempotencyKey\":\"x\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void futureDateAndInvalidAmountReturn400() throws Exception {
        Long a = assign(createStructure(), studentId, 100000, "ONE_TIME", TODAY.toString());
        // future
        mockMvc.perform(post("/api/payments").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feeAssignmentId\":" + a + ",\"amountMinorUnits\":1000,\"paidOn\":\"" + TODAY.plusDays(1) + "\",\"method\":\"CASH\",\"idempotencyKey\":\"f\"}"))
                .andExpect(status().isBadRequest());
        // zero
        mockMvc.perform(post("/api/payments").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feeAssignmentId\":" + a + ",\"amountMinorUnits\":0,\"paidOn\":\"" + TODAY + "\",\"method\":\"CASH\",\"idempotencyKey\":\"z\"}"))
                .andExpect(status().isBadRequest());
        // negative
        mockMvc.perform(post("/api/payments").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feeAssignmentId\":" + a + ",\"amountMinorUnits\":-5,\"paidOn\":\"" + TODAY + "\",\"method\":\"CASH\",\"idempotencyKey\":\"n\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refundIsAppendOnlyAndReducesCollected() throws Exception {
        Long a = assign(createStructure(), studentId, 100000, "ONE_TIME", TODAY.toString());
        String resp = mockMvc.perform(post("/api/payments").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feeAssignmentId\":" + a + ",\"amountMinorUnits\":100000,\"paidOn\":\"" + TODAY + "\",\"method\":\"CASH\",\"idempotencyKey\":\"r0\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int i = resp.indexOf("\"id\":") + 5; int j = resp.indexOf(',', i); Long payId = Long.parseLong(resp.substring(i, j));

        mockMvc.perform(post("/api/payments/" + payId + "/refund").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountMinorUnits\":40000,\"paidOn\":\"" + TODAY + "\",\"idempotencyKey\":\"r1\",\"reason\":\"partial refund\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/fees/assignment/" + a + "/ledger").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.balanceMinorUnits").value(40000)).andExpect(jsonPath("$.status").value("PARTIAL"));
    }

    // ---------- security ----------

    @Test
    void teacherHasNoFinancialAccess() throws Exception {
        Long s = createStructure();
        mockMvc.perform(get("/api/fee-structures").header("Authorization", "Bearer " + teacherToken)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/fee-structures").header("Authorization", "Bearer " + teacherToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"feeType\":\"OTHER\",\"amountMinorUnits\":1,\"currency\":\"INR\",\"frequency\":\"ONE_TIME\"}")).andExpect(status().isForbidden());
    }

    @Test
    void studentOwnOnlyAnd403Other() throws Exception {
        Long a = assign(createStructure(), studentId, 100000, "ONE_TIME", TODAY.toString());
        mockMvc.perform(get("/api/fees/student/" + studentId + "/ledger").header("Authorization", "Bearer " + studentToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/fees/me/ledger").header("Authorization", "Bearer " + studentToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/fees/student/" + otherStudentId + "/ledger").header("Authorization", "Bearer " + studentToken)).andExpect(status().isForbidden());
        // student cannot record payment
        mockMvc.perform(post("/api/payments").header("Authorization", "Bearer " + studentToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feeAssignmentId\":" + a + ",\"amountMinorUnits\":1000,\"paidOn\":\"" + TODAY + "\",\"method\":\"CASH\",\"idempotencyKey\":\"s\"}")).andExpect(status().isForbidden());
    }

    @Test
    void unauthenticated401() throws Exception {
        mockMvc.perform(get("/api/fee-structures")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/payments/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void existingModulesIntact() throws Exception {
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/teachers").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/sections").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/subjects").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/attendance").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
    }

    // ---------- helpers ----------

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
        int i = response.indexOf("\"token\":\"") + "\"token\":\"".length(); int j = response.indexOf('"', i);
        return response.substring(i, j);
    }
}
