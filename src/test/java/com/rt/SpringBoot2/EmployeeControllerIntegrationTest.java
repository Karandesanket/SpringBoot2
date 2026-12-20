package com.rt.SpringBoot2;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.security.test.context.support.WithMockUser;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rt.SpringBoot2.Dao.EmployeeDao;
import com.rt.entities.Employee;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "employee-admin", roles = "ADMIN")
class EmployeeControllerIntegrationTest {

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        JwtTestProperties.register(registry);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmployeeDao employeeDao;

    @BeforeEach
    void cleanDatabase() {
        employeeDao.deleteAll();
    }

    @AfterEach
    void cleanDatabaseAfterTest() {
        employeeDao.deleteAll();
    }

    @Test
    void registrationCreatesEmployeeAndReturns201() throws Exception {
        Employee employee = createEmployee("Registration", "registration@test.invalid", 50000);

        mockMvc.perform(post("/EmployeeRecord")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(employee)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Registration"))
                .andExpect(jsonPath("$.email").value("registration@test.invalid"))
                .andExpect(jsonPath("$.sal").value(50000));
    }

    @Test
    void registrationRejectsDuplicateEmailWith409() throws Exception {
        Employee employee = createEmployee("Duplicate", "duplicate@test.invalid", 50000);

        mockMvc.perform(post("/EmployeeRecord")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(employee)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/EmployeeRecord")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(employee)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.fieldErrors").exists());

        org.junit.jupiter.api.Assertions.assertEquals(1, employeeDao.count());
    }

    @Test
    void registrationNormalizesEmailBeforeSaving() throws Exception {
        Employee employee = createEmployee(
                "Normalized",
                "  NORMALIZED.TEST@TEST.INVALID  ",
                50000);

        mockMvc.perform(post("/EmployeeRecord")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(employee)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("normalized.test@test.invalid"));

        org.junit.jupiter.api.Assertions.assertEquals(
                1,
                employeeDao.count());
    }

    @Test
    void registrationRejectsInvalidSalaryWith400() throws Exception {
        Employee employee = createEmployee("Invalid", "invalid@test.invalid", -100);

        mockMvc.perform(post("/EmployeeRecord")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(employee)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.sal").exists());
    }

    @Test
    void updateUpdatesExistingEmployeeAndReturns200() throws Exception {
        Employee created = registerAndReturnEmployee(
                "UpdateOriginal", "update.original@test.invalid", 50000);

        created.setName("UpdateChanged");
        created.setSal(65000);

        mockMvc.perform(put("/EmployeeRecordUpdate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(created)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(created.getId()))
                .andExpect(jsonPath("$.name").value("UpdateChanged"))
                .andExpect(jsonPath("$.sal").value(65000));
    }

    @Test
    void updateAllowsEmployeeToRetainOwnEmail() throws Exception {
        Employee created = registerAndReturnEmployee(
                "OwnEmail", "own.email@test.invalid", 50000);

        mockMvc.perform(put("/EmployeeRecordUpdate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(created)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("own.email@test.invalid"));
    }

    @Test
    void updateRejectsDuplicateEmailWith409() throws Exception {
        Employee first = registerAndReturnEmployee(
                "FirstEmail", "first.email@test.invalid", 50000);
        registerAndReturnEmployee("SecondEmail", "second.email@test.invalid", 60000);

        first.setEmail("second.email@test.invalid");

        mockMvc.perform(put("/EmployeeRecordUpdate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void updateReturns404WhenEmployeeDoesNotExist() throws Exception {
        Employee missing = createEmployee("Missing", "missing@test.invalid", 50000);
        missing.setId(999999);

        mockMvc.perform(put("/EmployeeRecordUpdate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missing)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Employee not found with id: 999999"));
    }

    @Test
    void deleteRemovesExistingEmployeeAndReturns200() throws Exception {
        Employee created = registerAndReturnEmployee(
                "DeleteMe", "delete.me@test.invalid", 50000);

        mockMvc.perform(delete("/EmployeeRecordDelete/id/{id}", created.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string("Employee Deleted Successfully"));

        mockMvc.perform(get("/EmployeeRecordGet/id/{id}", created.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteReturns404WhenEmployeeDoesNotExist() throws Exception {
        mockMvc.perform(delete("/EmployeeRecordDelete/id/{id}", 999998))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getAllReturnsEmployeesWith200() throws Exception {
        registerAndReturnEmployee("GetAllOne", "get.all.one@test.invalid", 50000);
        registerAndReturnEmployee("GetAllTwo", "get.all.two@test.invalid", 60000);

        mockMvc.perform(get("/EmployeeRecordGetAll"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void getByIdReturnsEmployeeWith200() throws Exception {
        Employee created = registerAndReturnEmployee(
                "GetById", "get.by.id@test.invalid", 50000);

        mockMvc.perform(get("/EmployeeRecordGet/id/{id}", created.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(created.getId()))
                .andExpect(jsonPath("$.email").value("get.by.id@test.invalid"));
    }

    @Test
    void getByIdReturns404WhenEmployeeDoesNotExist() throws Exception {
        mockMvc.perform(get("/EmployeeRecordGet/id/{id}", 999997))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getByNameAndCombinedEndpointsWork() throws Exception {
        Employee created = registerAndReturnEmployee(
                "GetByName", "get.by.name@test.invalid", 50000);

        mockMvc.perform(get("/EmployeeRecordGet/name/{name}", created.getName()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("GetByName"));

        mockMvc.perform(get("/EmployeeRecordGet/id/{id}/name/{name}",
                        created.getId(), created.getName()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(created.getId()));
    }

    @Test
    void salaryRangeReturnsEmployeesIncludingBothBounds() throws Exception {
        registerAndReturnEmployee("BelowRange", "below.range@test.invalid", 19999);
        registerAndReturnEmployee("AtMinimum", "at.minimum@test.invalid", 20000);
        registerAndReturnEmployee("WithinRange", "within.range@test.invalid", 35000);
        registerAndReturnEmployee("AtMaximum", "at.maximum@test.invalid", 50000);
        registerAndReturnEmployee("AboveRange", "above.range@test.invalid", 50001);

        mockMvc.perform(get("/EmployeeRecord/salary-range")
                        .param("min", "20000")
                        .param("max", "50000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].sal", containsInAnyOrder(20000, 35000, 50000)));
    }

    @Test
    void salaryRangeReturns404WithSharedErrorResponseWhenNoEmployeesMatch() throws Exception {
        mockMvc.perform(get("/EmployeeRecord/salary-range")
                        .param("min", "20000")
                        .param("max", "50000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.fieldErrors").isMap())
                .andExpect(jsonPath("$.path").value("/EmployeeRecord/salary-range"));
    }

    @Test
    void salaryRangeRejectsNegativeAndReversedBoundsWithShared400Response() throws Exception {
        mockMvc.perform(get("/EmployeeRecord/salary-range")
                        .param("min", "-1")
                        .param("max", "50000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors").isMap())
                .andExpect(jsonPath("$.path").value("/EmployeeRecord/salary-range"));

        mockMvc.perform(get("/EmployeeRecord/salary-range")
                        .param("min", "20000")
                        .param("max", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/EmployeeRecord/salary-range")
                        .param("min", "50001")
                        .param("max", "50000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void salaryRangeRejectsMissingOrNonNumericParametersWithShared400Response() throws Exception {
        mockMvc.perform(get("/EmployeeRecord/salary-range")
                        .param("min", "20000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors").isMap());

        mockMvc.perform(get("/EmployeeRecord/salary-range")
                        .param("min", "not-a-number")
                        .param("max", "50000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors").isMap());
    }

    @Test
    void unsupportedMethodReturns405() throws Exception {
        mockMvc.perform(post("/EmployeeRecordGet/id/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    private Employee createEmployee(String name, String email, int salary) {
        Employee employee = new Employee();
        employee.setName(name);
        employee.setSal(salary);
        employee.setAddress("Pune");
        employee.setCountry("India");
        employee.setEmail(email);
        employee.setDate_of_birth(LocalDate.of(2000, 1, 15));
        return employee;
    }

    private Employee registerAndReturnEmployee(String name, String email, int salary)
            throws Exception {
        Employee employee = createEmployee(name, email, salary);

        MvcResult result = mockMvc.perform(post("/EmployeeRecord")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(employee)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readValue(
                result.getResponse().getContentAsString(), Employee.class);
    }
}