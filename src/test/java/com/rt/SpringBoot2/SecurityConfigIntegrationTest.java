package com.rt.SpringBoot2;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.hamcrest.Matchers.not;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.UUID;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rt.SpringBoot2.Dao.EmployeeDao;
import com.rt.SpringBoot2.Service.EmployeeKafkaProducer;
import com.rt.SpringBoot2.Service.EmployeeMongoService;
import com.rt.SpringBoot2.user.entity.User;
import com.rt.SpringBoot2.user.repository.UserRepository;
import com.rt.entities.Employee;
import com.rt.entities.EmployeeMongo;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityConfigIntegrationTest {

    private static final String TEST_JWT_SECRET = JwtTestProperties.SIGNING_KEY;

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        JwtTestProperties.register(registry);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmployeeDao employeeDao;

    @MockBean
    private EmployeeMongoService employeeMongoService;

    @MockBean
    private EmployeeKafkaProducer employeeKafkaProducer;

    @BeforeEach
    void cleanUsers() {
        userRepository.deleteAll();
        employeeDao.deleteAll();
    }

    @Test
    void employeeApiRejectsRequestsWithoutCredentials() throws Exception {
        mockMvc.perform(get("/EmployeeRecordGetAll"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/EmployeeRecord")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void mongoEmployeeApiRejectsRequestsWithoutCredentials() throws Exception {
        mockMvc.perform(get("/MongoEmployee"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/MongoEmployee")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void basicAuthenticationIsRejected() throws Exception {
        mockMvc.perform(get("/EmployeeRecordGetAll")
                        .header("Authorization", "Basic ZW1wbG95ZWU6ZW1wbG95ZWUxMjM="))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyGetHealthIsPublicAmongActuatorRoutes() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().is(not(401)));

        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/actuator/health"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registrationIsPublicAndUsernameLoginIssuesTokenForEmployeeApi() throws Exception {
        String username = unique("jwt-user");
        String email = unique("jwt") + "@example.com";
        register(username, email, "registered-password");

        String token = login(username, "registered-password");
        assertNotNull(token);

        mockMvc.perform(get("/EmployeeRecordGetAll")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        given(employeeMongoService.getAllEmployees()).willReturn(Collections.emptyList());
        mockMvc.perform(get("/MongoEmployee")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void userTokenCanReadButCannotWriteEmployeeApis() throws Exception {
        String username = unique("user-rbac");
        register(username, unique("user-rbac") + "@example.com", "registered-password");
        String token = login(username, "registered-password");
        String employeeJson = objectMapper.writeValueAsString(createEmployee(unique("user") + "@example.com"));
        String mongoEmployeeJson = objectMapper.writeValueAsString(
                createMongoEmployee(unique("user-mongo") + "@example.com"));

        mockMvc.perform(get("/EmployeeRecordGetAll")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        given(employeeMongoService.getAllEmployees()).willReturn(Collections.emptyList());
        mockMvc.perform(get("/MongoEmployee")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/EmployeeRecord")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/EmployeeRecordUpdate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/EmployeeRecordDelete/id/1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/send-message")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/MongoEmployee")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mongoEmployeeJson))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/MongoEmployee/test-id")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mongoEmployeeJson))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/MongoEmployee/test-id")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminTokenCanWriteRelationalMongoAndKafkaEmployeeEndpoints() throws Exception {
        String token = adminToken();
        Employee employee = createEmployee(unique("admin") + "@example.com");
        String employeeJson = objectMapper.writeValueAsString(employee);

        MvcResult createResult = mockMvc.perform(post("/EmployeeRecord")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson))
                .andExpect(status().isCreated())
                .andReturn();
        Employee savedEmployee = objectMapper.readValue(
                createResult.getResponse().getContentAsString(), Employee.class);

        savedEmployee.setName("Updated by admin");
        mockMvc.perform(put("/EmployeeRecordUpdate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(savedEmployee)))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/EmployeeRecordDelete/id/{id}", savedEmployee.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        EmployeeMongo mongoEmployee = createMongoEmployee(unique("admin-mongo") + "@example.com");
        String mongoEmployeeJson = objectMapper.writeValueAsString(mongoEmployee);
        mockMvc.perform(post("/MongoEmployee")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mongoEmployeeJson))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/MongoEmployee/test-id")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mongoEmployeeJson))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/MongoEmployee/test-id")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/send-message")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(employeeJson))
                .andExpect(status().isOk());
    }

    @Test
    void loginAcceptsEmailAsIdentifier() throws Exception {
        String username = unique("email-login");
        String email = unique("email") + "@example.com";
        register(username, email, "registered-password");

        assertNotNull(login(email, "registered-password"));
    }

    @Test
    void wrongPasswordAndUnknownIdentifierReturnUnauthorized() throws Exception {
        String username = unique("wrong-password");
        register(username, unique("wrong") + "@example.com", "registered-password");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(username, "incorrect-password")))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(unique("unknown"), "incorrect-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingAndInvalidTokensReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/EmployeeRecordGetAll"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/EmployeeRecordGetAll")
                        .header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/MongoEmployee")
                        .header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenReturnsUnauthorized() throws Exception {
        String expiredToken = signedToken(
                "SpringBoot2", new Date(System.currentTimeMillis() - 1_000));

        mockMvc.perform(get("/EmployeeRecordGetAll")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenWithoutExpirationReturnsUnauthorized() throws Exception {
        String tokenWithoutExpiration = signedToken("SpringBoot2", null);

        mockMvc.perform(get("/EmployeeRecordGetAll")
                        .header("Authorization", "Bearer " + tokenWithoutExpiration))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tamperedSignatureAndWrongIssuerReturnUnauthorized() throws Exception {
        String validToken = signedToken("SpringBoot2", new Date(System.currentTimeMillis() + 60_000));
        String[] parts = validToken.split("\\.");
        String replacement = parts[2].charAt(0) == 'A' ? "B" : "A";
        String tamperedToken = parts[0] + "." + parts[1] + "."
                + replacement + parts[2].substring(1);
        String wrongIssuerToken = signedToken("NotSpringBoot2", new Date(System.currentTimeMillis() + 60_000));

        mockMvc.perform(get("/EmployeeRecordGetAll")
                        .header("Authorization", "Bearer " + tamperedToken))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/EmployeeRecordGetAll")
                        .header("Authorization", "Bearer " + wrongIssuerToken))
                .andExpect(status().isUnauthorized());
    }

    private void register(String username, String email, String password) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\","
                                + "\"email\":\"" + email + "\","
                                + "\"password\":\"" + password + "\"}"))
                .andExpect(status().isCreated());
    }

    private String login(String usernameOrEmail, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(usernameOrEmail, password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").isNumber())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return response.get("accessToken").asText();
    }

    private String loginJson(String usernameOrEmail, String password) {
        return "{\"usernameOrEmail\":\"" + usernameOrEmail + "\","
                + "\"password\":\"" + password + "\"}";
    }

    private String adminToken() throws Exception {
        String username = unique("role-admin");
        User admin = new User();
        admin.setUsername(username);
        admin.setEmail(unique("role-admin") + "@example.com");
        admin.setPassword(passwordEncoder.encode("admin-test-password"));
        admin.setRole("ROLE_ADMIN");
        userRepository.save(admin);
        return login(username, "admin-test-password");
    }

    private String signedToken(String issuer, Date expiration) {
        JwtBuilder builder = Jwts.builder()
                .setIssuer(issuer)
                .setSubject("security-test-user")
                .claim("authorities", Collections.singletonList("ROLE_USER"))
                .setIssuedAt(new Date(System.currentTimeMillis() - 1_000));
        if (expiration != null) {
            builder.setExpiration(expiration);
        }
        return builder.signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(TEST_JWT_SECRET)),
                SignatureAlgorithm.HS256)
                .compact();
    }

    private Employee createEmployee(String email) {
        Employee employee = new Employee();
        employee.setName("RBAC Employee");
        employee.setSal(50_000);
        employee.setAddress("Pune");
        employee.setCountry("India");
        employee.setEmail(email);
        employee.setDate_of_birth(LocalDate.of(2000, 1, 15));
        return employee;
    }

    private EmployeeMongo createMongoEmployee(String email) {
        EmployeeMongo employee = new EmployeeMongo();
        employee.setName("RBAC Mongo Employee");
        employee.setSal(50_000.0);
        employee.setAddress("Pune");
        employee.setCountry("India");
        employee.setEmail(email);
        employee.setDateOfBirth(LocalDate.of(2000, 1, 15));
        return employee;
    }

    private String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

}