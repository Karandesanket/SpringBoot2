package com.rt.SpringBoot2.Service;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.rt.entities.Employee;

@Service
public class EmployeeKafkaProducer {

    private final KafkaTemplate<String, Employee> kafkaTemplate;

    public EmployeeKafkaProducer(KafkaTemplate<String, Employee> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendMessage(Employee employee) {

        kafkaTemplate.send("employee-topic", employee);

        System.out.println("Employee sent to Kafka: " + employee);
    }
}