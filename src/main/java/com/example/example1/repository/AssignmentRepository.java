package com.example.example1.repository;

import com.example.example1.model.Assignment;
import com.example.example1.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    List<Assignment> findByCourse(Course course);

    List<Assignment> findByCourseAndStatus(Course course, Assignment.AssignmentStatus status);

    List<Assignment> findByDueDateBeforeAndStatus(LocalDateTime date, Assignment.AssignmentStatus status);
}
