package com.rt.SpringBoot2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.rt.SpringBoot2.user.entity.User;
import com.rt.SpringBoot2.user.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserRegistrationIntegrationTest {

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        JwtTestProperties.register(registry);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanUsers() {
        userRepository.deleteAll();
    }

    @Test
    void registrationCreatesUserAndDoesNotReturnPassword() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"new-user\","
                                + "\"email\":\"new-user@example.com\","
                                + "\"password\":\"temporary-password\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.username").value("new-user"))
                .andExpect(jsonPath("$.email").value("new-user@example.com"))
                .andExpect(jsonPath("$.role").value("ROLE_USER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        assertEquals(1, userRepository.count());
        User storedUser = userRepository.findAll().get(0);
        assertEquals("ROLE_USER", storedUser.getRole());
        org.junit.jupiter.api.Assertions.assertNotEquals(
                "temporary-password", storedUser.getPassword());
        org.junit.jupiter.api.Assertions.assertTrue(
                passwordEncoder.matches("temporary-password", storedUser.getPassword()));
    }

    @Test
    void registrationCannotAssignAdminRole() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"attempted-admin\","
                                + "\"email\":\"attempted-admin@example.com\","
                                + "\"password\":\"temporary-password\","
                                + "\"role\":\"ROLE_ADMIN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("ROLE_USER"));

        User storedUser = userRepository.findByUsername("attempted-admin").orElseThrow();
        assertEquals("ROLE_USER", storedUser.getRole());
    }

    @Test
    void registrationRejectsUsernameDuplicatesIgnoringCase() throws Exception {
        register("CaseVariantUser", "first-case@example.com");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"casevariantuser\","
                                + "\"email\":\"second-case@example.com\","
                                + "\"password\":\"temporary-password\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Username is already registered"));
    }

    @Test
    void registrationRejectsMissingOrInvalidRequiredFields() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\" \","
                                + "\"email\":\"not-an-email\","
                                + "\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void registrationRejectsPasswordsShorterThanEightCharacters() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"short-password\","
                                + "\"email\":\"short@example.com\","
                                + "\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void duplicateUsernameReturnsConflict() throws Exception {
        register("duplicate-user", "first@example.com");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"duplicate-user\","
                                + "\"email\":\"second@example.com\","
                                + "\"password\":\"another-password\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Username is already registered"));
    }

    @Test
    void duplicateEmailReturnsConflict() throws Exception {
        register("first-user", "duplicate@example.com");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"second-user\","
                                + "\"email\":\"duplicate@example.com\","
                                + "\"password\":\"another-password\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email is already registered"));
    }

    private void register(String username, String email) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\","
                                + "\"email\":\"" + email + "\","
                                + "\"password\":\"temporary-password\"}"))
                .andExpect(status().isCreated());
    }
}