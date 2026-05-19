package com.example.example1.repository;

import com.example.example1.model.Course;
import com.example.example1.model.Exam;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    List<Exam> findByCourseOrderByCreatedAtDesc(Course course);
    List<Exam> findByStatus(Exam.ExamStatus status);
}
