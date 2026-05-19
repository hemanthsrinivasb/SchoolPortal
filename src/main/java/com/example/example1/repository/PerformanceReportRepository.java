package com.example.example1.repository;

import com.example.example1.model.PerformanceReport;
import com.example.example1.model.Person;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PerformanceReportRepository extends JpaRepository<PerformanceReport, Long> {
    Optional<PerformanceReport> findTopByStudentOrderByCreatedAtDesc(Person student);
}
