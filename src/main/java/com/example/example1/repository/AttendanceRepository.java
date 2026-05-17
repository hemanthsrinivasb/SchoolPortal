package com.example.example1.repository;

import com.example.example1.model.Attendance;
import com.example.example1.model.Person;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    List<Attendance> findByStudentOrderByDateDesc(Person student);

    List<Attendance> findByDateBetween(LocalDate from, LocalDate to);

    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.student = :student AND a.status = 'PRESENT'")
    long countPresentByStudent(Person student);

    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.student = :student")
    long countTotalByStudent(Person student);
}
