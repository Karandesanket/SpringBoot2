package com.rt.SpringBoot2.Service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.rt.SpringBoot2.Dao.EmployeeDao;
import com.rt.entities.Employee;
import com.rt.exception.DuplicateEmailException;
import com.rt.exception.EmployeeNotFoundException;
import com.rt.exception.InvalidSalaryRangeException;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeDao dao;

    @InjectMocks
    private EmployeeService employeeService;

    private Employee employee;

    @BeforeEach
    void setUp() {
        employee = new Employee(
                39,
                "Sanket",
                65000,
                "Pune",
                "India",
                "sanket@example.com",
                LocalDate.of(2000, 1, 15));
    }

    @Test
    void AddEmployee_SavesWhenEmailIsUnique() {
        when(dao.existsByEmail(employee.getEmail())).thenReturn(false);
        when(dao.save(employee)).thenReturn(employee);

        Employee result = employeeService.AddEmployee(employee);

        assertEquals(employee, result);
        verify(dao).existsByEmail(employee.getEmail());
        verify(dao).save(employee);
    }

    @Test
    void AddEmployee_ThrowsDuplicateEmailException() {
        when(dao.existsByEmail(employee.getEmail())).thenReturn(true);

        DuplicateEmailException exception = assertThrows(
                DuplicateEmailException.class,
                () -> employeeService.AddEmployee(employee));

        assertTrue(exception.getMessage().contains(employee.getEmail()));
        verify(dao).existsByEmail(employee.getEmail());
        verify(dao, never()).save(any(Employee.class));
    }

    @Test
    void UpdateEmployee_SavesSuccessfully() {
        when(dao.findById(employee.getId())).thenReturn(Optional.of(employee));
        when(dao.findByEmail(employee.getEmail())).thenReturn(Optional.of(employee));
        when(dao.save(employee)).thenReturn(employee);

        Employee result = employeeService.UpdateEmployee(employee);

        assertEquals(employee, result);
        verify(dao).findById(employee.getId());
        verify(dao).findByEmail(employee.getEmail());
        verify(dao).save(employee);
    }

    @Test
    void UpdateEmployee_ThrowsEmployeeNotFoundException() {
        when(dao.findById(employee.getId())).thenReturn(Optional.empty());

        EmployeeNotFoundException exception = assertThrows(
                EmployeeNotFoundException.class,
                () -> employeeService.UpdateEmployee(employee));

        assertTrue(exception.getMessage().contains("39"));
        verify(dao).findById(employee.getId());
        verify(dao, never()).findByEmail(any(String.class));
        verify(dao, never()).save(any(Employee.class));
    }

    @Test
    void UpdateEmployee_ThrowsDuplicateEmailExceptionForAnotherEmployee() {
        Employee anotherEmployee = new Employee(
                40,
                "Other Employee",
                70000,
                "Mumbai",
                "India",
                employee.getEmail(),
                LocalDate.of(1998, 5, 20));

        when(dao.findById(employee.getId())).thenReturn(Optional.of(employee));
        when(dao.findByEmail(employee.getEmail())).thenReturn(Optional.of(anotherEmployee));

        DuplicateEmailException exception = assertThrows(
                DuplicateEmailException.class,
                () -> employeeService.UpdateEmployee(employee));

        assertTrue(exception.getMessage().contains(employee.getEmail()));
        verify(dao).findById(employee.getId());
        verify(dao).findByEmail(employee.getEmail());
        verify(dao, never()).save(any(Employee.class));
    }

    @Test
    void UpdateEmployee_AllowsEmployeeOwnEmail() {
        when(dao.findById(employee.getId())).thenReturn(Optional.of(employee));
        when(dao.findByEmail(employee.getEmail())).thenReturn(Optional.of(employee));
        when(dao.save(employee)).thenReturn(employee);

        Employee result = employeeService.UpdateEmployee(employee);

        assertEquals(employee, result);
        verify(dao).save(employee);
    }

    @Test
    void DeleteEmployee_DeletesSuccessfully() {
        when(dao.findById(employee.getId())).thenReturn(Optional.of(employee));

        employeeService.DeleteEmployee(employee.getId());

        verify(dao).findById(employee.getId());
        verify(dao).deleteById(employee.getId());
    }

    @Test
    void DeleteEmployee_ThrowsEmployeeNotFoundException() {
        when(dao.findById(employee.getId())).thenReturn(Optional.empty());

        EmployeeNotFoundException exception = assertThrows(
                EmployeeNotFoundException.class,
                () -> employeeService.DeleteEmployee(employee.getId()));

        assertTrue(exception.getMessage().contains("39"));
        verify(dao).findById(employee.getId());
        verify(dao, never()).deleteById(employee.getId());
    }

    @Test
    void GetEmployee_FindsById() {
        when(dao.findById(employee.getId())).thenReturn(Optional.of(employee));

        Optional<Employee> result = employeeService.GetEmployee(employee.getId());

        assertTrue(result.isPresent());
        assertEquals(employee, result.orElse(null));
        verify(dao).findById(employee.getId());
    }

    @Test
    void GetEmployeeByName_FindsByName() {
        when(dao.findByName(employee.getName())).thenReturn(Optional.of(employee));

        Optional<Employee> result = employeeService.GetEmployeeByName(employee.getName());

        assertTrue(result.isPresent());
        assertEquals(employee, result.orElse(null));
        verify(dao).findByName(employee.getName());
    }

    @Test
    void GetEmployeeByIdAndName_FindsByBothFields() {
        when(dao.findByIdAndName(employee.getId(), employee.getName()))
                .thenReturn(Optional.of(employee));

        Optional<Employee> result = employeeService.GetEmployeeByIdAndName(
                employee.getId(), employee.getName());

        assertTrue(result.isPresent());
        assertEquals(employee, result.orElse(null));
        verify(dao).findByIdAndName(employee.getId(), employee.getName());
    }

    @Test
    void GetAllEmployees_ReturnsAllEmployees() {
        Employee secondEmployee = new Employee(
                40,
                "Second Employee",
                70000,
                "Mumbai",
                "India",
                "second@example.com",
                LocalDate.of(1998, 5, 20));
        List<Employee> employees = Arrays.asList(employee, secondEmployee);

        when(dao.findAll()).thenReturn(employees);

        List<Employee> result = employeeService.GetAllEmployees();

        assertEquals(2, result.size());
        assertEquals(employees, result);
        verify(dao).findAll();
    }

    @Test
    void GetEmployeesBySalaryRange_ReturnsMatchesForInclusiveBounds() {
        List<Employee> employees = Arrays.asList(employee);
        when(dao.findBySalBetween(65000, 65000)).thenReturn(employees);

        List<Employee> result = employeeService.GetEmployeesBySalaryRange(65000, 65000);

        assertEquals(employees, result);
        verify(dao).findBySalBetween(65000, 65000);
    }

    @Test
    void GetEmployeesBySalaryRange_ThrowsWhenNoEmployeesMatch() {
        when(dao.findBySalBetween(20000, 50000)).thenReturn(java.util.Collections.emptyList());

        assertThrows(
                EmployeeNotFoundException.class,
                () -> employeeService.GetEmployeesBySalaryRange(20000, 50000));

        verify(dao).findBySalBetween(20000, 50000);
    }

    @Test
    void GetEmployeesBySalaryRange_RejectsNegativeBounds() {
        assertThrows(
                InvalidSalaryRangeException.class,
                () -> employeeService.GetEmployeesBySalaryRange(-1, 50000));

        verify(dao, never()).findBySalBetween(anyInt(), anyInt());
    }

    @Test
    void GetEmployeesBySalaryRange_RejectsMinimumGreaterThanMaximum() {
        assertThrows(
                InvalidSalaryRangeException.class,
                () -> employeeService.GetEmployeesBySalaryRange(50001, 50000));

        verify(dao, never()).findBySalBetween(anyInt(), anyInt());
    }
}
