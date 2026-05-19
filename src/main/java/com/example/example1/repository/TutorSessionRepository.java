package com.example.example1.repository;

import com.example.example1.model.Person;
import com.example.example1.model.TutorSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TutorSessionRepository extends JpaRepository<TutorSession, Long> {
    List<TutorSession> findByStudentOrderByCreatedAtDesc(Person student);
    Optional<TutorSession> findByIdAndStudent(Long id, Person student);
}
