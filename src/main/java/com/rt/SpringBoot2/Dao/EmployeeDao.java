package com.rt.SpringBoot2.Dao;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.rt.entities.Employee;

@Repository
public interface EmployeeDao extends JpaRepository<Employee, Integer> {

    Optional<Employee> findByName(String name);

    List<Employee> findAllByName(String name);

    Optional<Employee> findByIdAndName(int id, String name);

    Optional<Employee> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Employee> findBySalBetween(int min, int max);
}