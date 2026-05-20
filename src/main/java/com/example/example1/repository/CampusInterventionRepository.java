package com.example.example1.repository;

import com.example.example1.model.CampusIntervention;
import com.example.example1.model.Person;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface CampusInterventionRepository extends JpaRepository<CampusIntervention, Long> {

    List<CampusIntervention> findByStudentOrderByCreatedAtDesc(Person student);

    List<CampusIntervention> findByCreatedAtAfterOrderByCreatedAtDesc(LocalDateTime since);

    boolean existsByStudentAndCreatedAtAfter(Person student, LocalDateTime since);
}
