package com.example.example1.repository;

import com.example.example1.model.Course;
import com.example.example1.model.Timetable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TimetableRepository extends JpaRepository<Timetable, Long> {

    List<Timetable> findByDayOfWeekOrderByStartTimeAsc(Timetable.DayOfWeek dayOfWeek);

    List<Timetable> findByCourse(Course course);

    List<Timetable> findAllByOrderByDayOfWeekAscStartTimeAsc();
}
