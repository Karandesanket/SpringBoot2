package com.rt.SpringBoot2.Service;

import java.util.Locale;
import java.util.Optional;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rt.SpringBoot2.Dao.EmployeeDao;
import com.rt.entities.Employee;
import com.rt.exception.DuplicateEmailException;
import com.rt.exception.EmployeeNotFoundException;
import com.rt.exception.InvalidSalaryRangeException;

@Service
public class EmployeeService {

    @Autowired
    private EmployeeDao dao;

    @Transactional
    public Employee AddEmployee(Employee e) {
        String normalizedEmail = normalizeEmail(e.getEmail());
        e.setEmail(normalizedEmail);

        if (dao.existsByEmail(normalizedEmail)) {
            throw new DuplicateEmailException(
                    "Employee already exists with email: " + normalizedEmail);
        }

        return dao.save(e);
    }

    @Transactional
    public Employee UpdateEmployee(Employee e) {
        String normalizedEmail = normalizeEmail(e.getEmail());
        e.setEmail(normalizedEmail);

        dao.findById(e.getId())
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee not found with id: " + e.getId()));

        Optional<Employee> employeeWithEmail = dao.findByEmail(normalizedEmail);

        if (employeeWithEmail.isPresent()
                && employeeWithEmail.get().getId() != e.getId()) {
            throw new DuplicateEmailException(
                    "Employee already exists with email: " + normalizedEmail);
        }

        return dao.save(e);
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public void DeleteEmployee(int id) {
        dao.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee not found with id: " + id));

        dao.deleteById(id);
    }

    public Optional<Employee> GetEmployee(int id) {
        Optional<Employee> employee = dao.findById(id);

        if (employee.isEmpty()) {
            throw new EmployeeNotFoundException("Employee not found with id: " + id);
        }

        return employee;
    }

    public Optional<Employee> GetEmployeeByName(String name) {
        Optional<Employee> employee = dao.findByName(name);

        if (employee.isEmpty()) {
            throw new EmployeeNotFoundException("Employee not found with name: " + name);
        }

        return employee;
    }

    public List<Employee> GetEmployeesByName(String name) {
        List<Employee> employees = dao.findAllByName(name);

        if (employees.isEmpty()) {
            throw new EmployeeNotFoundException("Employee not found with name: " + name);
        }

        return employees;
    }

    public Employee GetEmployeeByEmail(String email) {
        String normalizedEmail = normalizeEmail(email);

        return dao.findByEmail(normalizedEmail)
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee not found with email: " + normalizedEmail));
    }

    public Optional<Employee> GetEmployeeByIdAndName(int id, String name) {
        Optional<Employee> employee = dao.findByIdAndName(id, name);

        if (employee.isEmpty()) {
            throw new EmployeeNotFoundException(
                    "Employee not found with id: " + id + " and name: " + name);
        }

        return employee;
    }

    public List<Employee> GetAllEmployees() {
        return dao.findAll();
    }

    public List<Employee> GetEmployeesBySalaryRange(int min, int max) {
        if (min < 0 || max < 0) {
            throw new InvalidSalaryRangeException(
                    "Minimum and maximum salary must be non-negative");
        }

        if (min > max) {
            throw new InvalidSalaryRangeException(
                    "Minimum salary must be less than or equal to maximum salary");
        }

        List<Employee> employees = dao.findBySalBetween(min, max);

        if (employees.isEmpty()) {
            throw new EmployeeNotFoundException(
                    "No employees found with salary between " + min + " and " + max);
        }

        return employees;
    }
}