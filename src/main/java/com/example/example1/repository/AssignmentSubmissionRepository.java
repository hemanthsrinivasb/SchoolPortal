package com.example.example1.repository;

import com.example.example1.model.Assignment;
import com.example.example1.model.AssignmentSubmission;
import com.example.example1.model.Person;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AssignmentSubmissionRepository extends JpaRepository<AssignmentSubmission, Long> {

    Optional<AssignmentSubmission> findByStudentAndAssignment(Person student, Assignment assignment);

    List<AssignmentSubmission> findByAssignmentOrderBySubmittedAtAsc(Assignment assignment);

    List<AssignmentSubmission> findByStudentOrderBySubmittedAtDesc(Person student);
}
