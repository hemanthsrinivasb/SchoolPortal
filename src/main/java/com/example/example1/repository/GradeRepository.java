package com.example.example1.repository;

import com.example.example1.model.Course;
import com.example.example1.model.Grade;
import com.example.example1.model.Person;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface GradeRepository extends JpaRepository<Grade, Long> {

    List<Grade> findByStudentOrderByCreatedAtDesc(Person student);

    List<Grade> findByCourseOrderByCreatedAtDesc(Course course);

    List<Grade> findByStudentAndCourse(Person student, Course course);

    @Query("SELECT AVG(g.score / g.maxScore * 100) FROM Grade g WHERE g.student = :student")
    Double averagePercentageByStudent(@Param("student") Person student);
}
