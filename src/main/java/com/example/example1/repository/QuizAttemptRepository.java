package com.example.example1.repository;

import com.example.example1.model.QuizAttempt;
import com.example.example1.model.TutorSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {
    List<QuizAttempt> findBySessionOrderByIdAsc(TutorSession session);
}
