package com.rt.SpringBoot2.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.rt.SpringBoot2.Dao.EmployeeMongoRepository;
import com.rt.entities.EmployeeMongo;
import com.rt.exception.DuplicateEmailException;
import com.rt.exception.EmployeeNotFoundException;

@Service
public class EmployeeMongoService {

    private final EmployeeMongoRepository repository;

    public EmployeeMongoService(EmployeeMongoRepository repository) {
        this.repository = repository;
    }

    public EmployeeMongo saveEmployee(EmployeeMongo employee) {
        normalizeAndCheckDuplicateEmail(employee);
        employee.setId(null);
        return repository.save(employee);
    }

    public List<EmployeeMongo> getAllEmployees() {
        return repository.findAll();
    }

    public EmployeeMongo getEmployeeById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee not found with id: " + id));
    }

    public EmployeeMongo updateEmployee(String id, EmployeeMongo employee) {
        EmployeeMongo existingEmployee = getEmployeeById(id);

        normalizeEmail(employee);

        Optional<EmployeeMongo> employeeWithEmail =
                repository.findByEmail(employee.getEmail());

        if (employeeWithEmail.isPresent()
                && !employeeWithEmail.get().getId().equals(id)) {
            throw new DuplicateEmailException(
                    "Employee already exists with email: " + employee.getEmail());
        }

        existingEmployee.setName(employee.getName());
        existingEmployee.setSal(employee.getSal());
        existingEmployee.setAddress(employee.getAddress());
        existingEmployee.setCountry(employee.getCountry());
        existingEmployee.setEmail(employee.getEmail());
        existingEmployee.setDateOfBirth(employee.getDateOfBirth());

        return repository.save(existingEmployee);
    }

    public void deleteEmployee(String id) {
        getEmployeeById(id);
        repository.deleteById(id);
    }

    public List<EmployeeMongo> findEmployeesByName(String name) {
        List<EmployeeMongo> employees = repository.findByName(name);

        if (employees.isEmpty()) {
            throw new EmployeeNotFoundException(
                    "Employee not found with name: " + name);
        }

        return employees;
    }

    public boolean checkDuplicateEmail(String email) {
        String normalizedEmail = normalizeEmail(email);
        return repository.existsByEmail(normalizedEmail);
    }

    private void normalizeAndCheckDuplicateEmail(EmployeeMongo employee) {
        normalizeEmail(employee);

        if (checkDuplicateEmail(employee.getEmail())) {
            throw new DuplicateEmailException(
                    "Employee already exists with email: " + employee.getEmail());
        }
    }

    private void normalizeEmail(EmployeeMongo employee) {
        employee.setEmail(normalizeEmail(employee.getEmail()));
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
