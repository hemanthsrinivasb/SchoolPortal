package com.example.example1.service;

import com.example.example1.event.CampusEventProducer;
import com.example.example1.model.Attendance;
import com.example.example1.model.Course;
import com.example.example1.model.Person;
import com.example.example1.repository.AttendanceRepository;
import com.example.example1.repository.CoursesRepository;
import com.example.example1.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final PersonRepository personRepository;
    private final CoursesRepository coursesRepository;
    private final CampusEventProducer eventProducer;

    public Attendance markAttendance(Integer personId, Integer courseId, LocalDate date, Attendance.AttendanceStatus status) {
        Person student = personRepository.findById(personId)
                .orElseThrow(() -> new RuntimeException("Student not found: " + personId));
        Course course = coursesRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found: " + courseId));

        Attendance attendance = new Attendance();
        attendance.setStudent(student);
        attendance.setCourse(course);
        attendance.setDate(date);
        attendance.setStatus(status);
        Attendance saved = attendanceRepository.save(attendance);
        eventProducer.sendEvent("ATTENDANCE_MARKED", saved.getId(), "system",
                "student=" + personId + " course=" + courseId + " status=" + status.name());
        return saved;
    }

    public List<Attendance> getAttendanceForStudent(Integer personId) {
        Person student = personRepository.findById(personId)
                .orElseThrow(() -> new RuntimeException("Student not found: " + personId));
        return attendanceRepository.findByStudentOrderByDateDesc(student);
    }

    public Map<String, Long> getAttendanceSummary(Integer personId) {
        Person student = personRepository.findById(personId)
                .orElseThrow(() -> new RuntimeException("Student not found: " + personId));
        long present = attendanceRepository.countPresentByStudent(student);
        long total = attendanceRepository.countTotalByStudent(student);
        return Map.of("present", present, "total", total,
                "absent", total - present,
                "percentage", total == 0 ? 0 : (present * 100) / total);
    }

    public List<Attendance> getAttendanceBetween(LocalDate from, LocalDate to) {
        return attendanceRepository.findByDateBetween(from, to);
    }
}
