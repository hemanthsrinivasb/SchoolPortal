package com.example.example1.repository;

import com.example.example1.model.Exam;
import com.example.example1.model.ExamQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamQuestionRepository extends JpaRepository<ExamQuestion, Long> {
    List<ExamQuestion> findByExamOrderByIdAsc(Exam exam);
    long countByExam(Exam exam);
}
