package com.example.example1.service;

import com.example.example1.model.Course;
import com.example.example1.model.Timetable;
import com.example.example1.repository.CoursesRepository;
import com.example.example1.repository.TimetableRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TimetableService {

    private final TimetableRepository timetableRepository;
    private final CoursesRepository coursesRepository;

    public Timetable addEntry(Integer courseId, Timetable.DayOfWeek dayOfWeek,
                              LocalTime startTime, LocalTime endTime,
                              String room, String teacherName) {
        Course course = coursesRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + courseId));
        Timetable entry = new Timetable();
        entry.setCourse(course);
        entry.setDayOfWeek(dayOfWeek);
        entry.setStartTime(startTime);
        entry.setEndTime(endTime);
        entry.setRoom(room);
        entry.setTeacherName(teacherName);
        return timetableRepository.save(entry);
    }

    public List<Timetable> getFullTimetable() {
        return timetableRepository.findAllByOrderByDayOfWeekAscStartTimeAsc();
    }

    public List<Timetable> getByDay(Timetable.DayOfWeek dayOfWeek) {
        return timetableRepository.findByDayOfWeekOrderByStartTimeAsc(dayOfWeek);
    }

    public List<Timetable> getByCourse(Integer courseId) {
        Course course = coursesRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + courseId));
        return timetableRepository.findByCourse(course);
    }

    public void deleteEntry(Long id) {
        timetableRepository.deleteById(id);
    }
}
