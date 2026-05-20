package com.example.example1.service;

import com.example.example1.event.CampusEventProducer;
import com.example.example1.model.Course;
import com.example.example1.model.Grade;
import com.example.example1.model.Person;
import com.example.example1.repository.CoursesRepository;
import com.example.example1.repository.GradeRepository;
import com.example.example1.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GradeService {

    private final GradeRepository gradeRepository;
    private final PersonRepository personRepository;
    private final CoursesRepository coursesRepository;
    private final CampusEventProducer eventProducer;

    public Grade addGrade(Integer studentId, Integer courseId, Grade.ExamType examType,
                          Double score, Double maxScore, String semester, String academicYear) {
        Person student = personRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found: " + studentId));
        Course course = coursesRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + courseId));

        Grade grade = new Grade();
        grade.setStudent(student);
        grade.setCourse(course);
        grade.setExamType(examType);
        grade.setScore(score);
        grade.setMaxScore(maxScore);
        grade.setGrade(calculateLetterGrade(score, maxScore));
        grade.setSemester(semester);
        grade.setAcademicYear(academicYear);
        Grade saved = gradeRepository.save(grade);
        eventProducer.sendEvent("GRADE_UPDATED", saved.getId(), "system",
                "student=" + studentId + " course=" + courseId + " score=" + score + "/" + maxScore);
        return saved;
    }

    public List<Grade> getGradesForStudent(Integer studentId) {
        Person student = personRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found: " + studentId));
        return gradeRepository.findByStudentOrderByCreatedAtDesc(student);
    }

    public Map<String, Object> getGradeSummary(Integer studentId) {
        Person student = personRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found: " + studentId));
        List<Grade> grades = gradeRepository.findByStudentOrderByCreatedAtDesc(student);
        Double avgPct = gradeRepository.averagePercentageByStudent(student);

        Map<String, Long> distribution = new LinkedHashMap<>();
        distribution.put("A", grades.stream().filter(g -> "A".equals(g.getGrade())).count());
        distribution.put("B", grades.stream().filter(g -> "B".equals(g.getGrade())).count());
        distribution.put("C", grades.stream().filter(g -> "C".equals(g.getGrade())).count());
        distribution.put("D", grades.stream().filter(g -> "D".equals(g.getGrade())).count());
        distribution.put("F", grades.stream().filter(g -> "F".equals(g.getGrade())).count());

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalGrades", grades.size());
        summary.put("averagePercentage", avgPct != null ? Math.round(avgPct * 10.0) / 10.0 : 0.0);
        summary.put("overallLetterGrade", avgPct != null ? calculateLetterGrade(avgPct, 100.0) : "N/A");
        summary.put("distribution", distribution);
        return summary;
    }

    public List<Grade> getGradesForCourse(Integer courseId) {
        Course course = coursesRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + courseId));
        return gradeRepository.findByCourseOrderByCreatedAtDesc(course);
    }

    private String calculateLetterGrade(Double score, Double maxScore) {
        double pct = (score / maxScore) * 100.0;
        if (pct >= 90) return "A";
        if (pct >= 80) return "B";
        if (pct >= 70) return "C";
        if (pct >= 60) return "D";
        return "F";
    }
}
