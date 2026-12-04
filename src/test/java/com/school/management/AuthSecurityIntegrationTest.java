package com.school.management;

import com.school.management.entity.User;
import com.school.management.repository.RoleRepository;
import com.school.management.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end security tests against the real app + seeded MySQL.
 * @Transactional rolls back any rows created so the database is left untouched.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthSecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    // ---------- registration ----------

    @Test
    void registerSuccessReturnsStudentAndNeverPasswordHash() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"new_student\",\"email\":\"new_student@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.username").value("new_student"))
                .andExpect(jsonPath("$.email").value("new_student@example.com"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void registerIgnoresArbitraryPrivilegedRole() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"sneaky\",\"email\":\"sneaky@example.com\",\"password\":\"password123\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT")); // never ADMIN from public registration
    }

    @Test
    void registerRejectsInvalidInput() throws Exception {
        // blank username, invalid email, short password
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"email\":\"not-an-email\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors").exists());
    }

    @Test
    void registerRejectsDuplicateUsername() throws Exception {
        String body = "{\"username\":\"dupe_user\",\"email\":\"dupe1@example.com\",\"password\":\"password123\"}";
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"dupe_user\",\"email\":\"other@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void registerRejectsDuplicateEmail() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"user_a\",\"email\":\"dupe@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"user_b\",\"email\":\"dupe@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isConflict());
    }

    // ---------- login ----------

    @Test
    void loginSuccessReturnsJwt() throws Exception {
        registerStudent("login_user", "login_user@example.com", "password123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"login_user\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInMs").isNumber())
                .andExpect(jsonPath("$.user.username").value("login_user"))
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void loginByEmailWorks() throws Exception {
        registerStudent("email_login", "email_login@example.com", "password123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"email_login@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void loginInvalidCredentialsReturns401() throws Exception {
        registerStudent("real_user", "real_user@example.com", "password123");

        // wrong password
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"real_user\",\"password\":\"WRONG\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));

        // unknown user
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ghost\",\"password\":\"password123\"}"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- /me + token validation ----------

    @Test
    void meRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // invalid token
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer not.a.realtoken"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meReturnsProfileWithValidToken() throws Exception {
        registerStudent("me_user", "me_user@example.com", "password123");
        String token = loginAndGetToken("me_user", "password123");

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("me_user"))
                .andExpect(jsonPath("$.email").value("me_user@example.com"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    // ---------- unauthorized (no token) ----------

    @Test
    void protectedEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/classes")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/sections")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/subjects")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/students")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/test")).andExpect(status().isUnauthorized());
    }

    // ---------- role-based access control ----------

    @Test
    void studentCanReadButNotPerformAdminWrites() throws Exception {
        registerStudent("plain_student", "plain_student@example.com", "password123");
        String token = loginAndGetToken("plain_student", "password123");

        // reads permitted
        mockMvc.perform(get("/api/classes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // admin writes forbidden -> 403
        mockMvc.perform(post("/api/classes").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"className\":\"X\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));

        mockMvc.perform(post("/api/subjects").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"subjectName\":\"X\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/students").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"admissionNumber\":\"A1\",\"firstName\":\"X\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanAccessAdministrativeApisAndExistingCrudStillWorks() throws Exception {
        String token = createAdminAndLogin("boss_admin", "boss_admin@example.com", "password123");

        // existing CRUD still works for admin; nothing renamed/broken
        mockMvc.perform(post("/api/classes").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"className\":\"Grade 10\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.className").value("Grade 10"));

        mockMvc.perform(get("/api/classes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/test").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    // ---------- logout ----------

    @Test
    void logoutRevokesToken() throws Exception {
        registerStudent("logout_user", "logout_user@example.com", "password123");
        String token = loginAndGetToken("logout_user", "password123");

        // works before logout
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // logout -> 204
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // same token now rejected -> 401
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    // ---------- helpers ----------

    private void registerStudent(String username, String email, String password) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(roleRepository.findByRoleName("STUDENT").orElseThrow());
        user.setActive(Boolean.TRUE);
        userRepository.save(user);
    }

    private String createAdminAndLogin(String username, String email, String password) throws Exception {
        User admin = new User();
        admin.setUsername(username);
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(roleRepository.findByRoleName("ADMIN").orElseThrow());
        admin.setActive(Boolean.TRUE);
        userRepository.save(admin);
        return loginAndGetToken(username, password);
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        // extract "token":"..."
        int i = response.indexOf("\"token\":\"") + "\"token\":\"".length();
        int j = response.indexOf('"', i);
        return response.substring(i, j);
    }
}
