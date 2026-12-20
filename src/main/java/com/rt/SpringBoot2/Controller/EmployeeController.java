package com.rt.SpringBoot2.Controller;

import java.util.List;
import java.util.Optional;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.rt.SpringBoot2.Service.EmployeeKafkaProducer;
import com.rt.SpringBoot2.Service.EmployeeService;
import com.rt.entities.Employee;

@RestController
public class EmployeeController {

    @Autowired
    private EmployeeService service;

    @Autowired
    private EmployeeKafkaProducer kafkaProducer;

    @PostMapping("/EmployeeRecord")
    public ResponseEntity<Employee> AddEmployee(@Valid @RequestBody Employee e) {
        Employee registeredEmployee = service.AddEmployee(e);
        return new ResponseEntity<>(registeredEmployee, HttpStatus.CREATED);
    }

    @PutMapping("/EmployeeRecordUpdate")
    public Employee UpdateEmployee(@Valid @RequestBody Employee e) {
        return service.UpdateEmployee(e);
    }

    @DeleteMapping("/EmployeeRecordDelete/id/{id}")
    public String DeleteEmployee(@PathVariable int id) {
        service.DeleteEmployee(id);
        return "Employee Deleted Successfully";
    }

    @GetMapping("/EmployeeRecordGet/id/{id}")
    public Optional<Employee> GetEmployee(@PathVariable int id) {
        return service.GetEmployee(id);
    }

    @GetMapping("/EmployeeRecordGet/name/{name}")
    public ResponseEntity<List<Employee>> GetEmployeesByName(@PathVariable String name) {
        if (name == null || name.trim().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        List<Employee> employees = service.GetEmployeesByName(name);
        return new ResponseEntity<>(employees, HttpStatus.OK);
    }

    @GetMapping("/EmployeeRecordGet/email/{email}")
    public ResponseEntity<Employee> GetEmployeeByEmail(@PathVariable String email) {
        Employee employee = service.GetEmployeeByEmail(email);
        return new ResponseEntity<>(employee, HttpStatus.OK);
    }

    @GetMapping("/EmployeeRecordGet/id/{id}/name/{name}")
    public Optional<Employee> GetEmployeeByIdAndName(
            @PathVariable int id,
            @PathVariable String name) {
        return service.GetEmployeeByIdAndName(id, name);
    }

    @GetMapping("/EmployeeRecordGetAll")
    public List<Employee> GetAllEmployees() {
        return service.GetAllEmployees();
    }

    @GetMapping("/EmployeeRecord/salary-range")
    public ResponseEntity<List<Employee>> GetEmployeesBySalaryRange(
            @RequestParam("min") int min,
            @RequestParam("max") int max) {
        List<Employee> employees = service.GetEmployeesBySalaryRange(min, max);
        return new ResponseEntity<>(employees, HttpStatus.OK);
    }

    @PostMapping("/send-message")
    public String sendMessage(@RequestBody Employee employee) {
        kafkaProducer.sendMessage(employee);
        return "Employee sent successfully to Kafka!";
    }
}