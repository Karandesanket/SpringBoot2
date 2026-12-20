package com.rt.SpringBoot2.Dao;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.rt.entities.EmployeeMongo;

public interface EmployeeMongoRepository
        extends MongoRepository<EmployeeMongo, String> {

    List<EmployeeMongo> findByName(String name);

    Optional<EmployeeMongo> findByEmail(String email);

    boolean existsByEmail(String email);
}
