package com.rt.SpringBoot2.Controller;

import java.util.List;

import javax.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rt.SpringBoot2.Service.EmployeeMongoService;
import com.rt.entities.EmployeeMongo;

@RestController
@RequestMapping("/MongoEmployee")
public class EmployeeMongoController {

    private final EmployeeMongoService service;

    public EmployeeMongoController(EmployeeMongoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<EmployeeMongo> registerEmployee(
            @Valid @RequestBody EmployeeMongo employee) {
        EmployeeMongo savedEmployee = service.saveEmployee(employee);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedEmployee);
    }

    @GetMapping
    public ResponseEntity<List<EmployeeMongo>> getAllEmployees() {
        List<EmployeeMongo> employees = service.getAllEmployees();
        return ResponseEntity.ok(employees);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeeMongo> getEmployeeById(
            @PathVariable String id) {
        EmployeeMongo employee = service.getEmployeeById(id);
        return ResponseEntity.ok(employee);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmployeeMongo> updateEmployee(
            @PathVariable String id,
            @Valid @RequestBody EmployeeMongo employee) {
        EmployeeMongo updatedEmployee = service.updateEmployee(id, employee);
        return ResponseEntity.ok(updatedEmployee);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteEmployee(@PathVariable String id) {
        service.deleteEmployee(id);
        return ResponseEntity.ok("Employee deleted successfully");
    }

    @GetMapping("/name/{name}")
    public ResponseEntity<List<EmployeeMongo>> findEmployeesByName(
            @PathVariable String name) {
        List<EmployeeMongo> employees = service.findEmployeesByName(name);
        return ResponseEntity.ok(employees);
    }
}
