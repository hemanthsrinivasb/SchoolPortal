package com.example.example1.repository;

import com.example.example1.model.Exam;
import com.example.example1.model.ExamSubmission;
import com.example.example1.model.Person;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamSubmissionRepository extends JpaRepository<ExamSubmission, Long> {
    Optional<ExamSubmission> findByExamAndStudent(Exam exam, Person student);
    List<ExamSubmission> findByExamOrderBySubmittedAtAsc(Exam exam);
    List<ExamSubmission> findByStudentOrderBySubmittedAtDesc(Person student);
}
