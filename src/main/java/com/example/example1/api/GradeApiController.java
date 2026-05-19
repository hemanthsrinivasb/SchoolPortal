package com.example.example1.api;

import com.example.example1.model.Grade;
import com.example.example1.service.GradeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/grades")
@RequiredArgsConstructor
@Tag(name = "Grades", description = "Student grade management")
@SecurityRequirement(name = "bearerAuth")
public class GradeApiController {

    private final GradeService gradeService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add a grade for a student (Admin only)")
    public ResponseEntity<Grade> addGrade(
            @RequestParam Integer studentId,
            @RequestParam Integer courseId,
            @RequestParam Grade.ExamType examType,
            @RequestParam Double score,
            @RequestParam Double maxScore,
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String academicYear) {
        return ResponseEntity.ok(gradeService.addGrade(studentId, courseId, examType,
                score, maxScore, semester, academicYear));
    }

    @GetMapping("/student/{studentId}")
    @Operation(summary = "Get all grades for a student")
    public ResponseEntity<List<Grade>> getStudentGrades(@PathVariable Integer studentId) {
        return ResponseEntity.ok(gradeService.getGradesForStudent(studentId));
    }

    @GetMapping("/student/{studentId}/summary")
    @Operation(summary = "Get GPA and grade distribution summary for a student")
    public ResponseEntity<Map<String, Object>> getGradeSummary(@PathVariable Integer studentId) {
        return ResponseEntity.ok(gradeService.getGradeSummary(studentId));
    }

    @GetMapping("/course/{courseId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all grades for a course (Admin only)")
    public ResponseEntity<List<Grade>> getCourseGrades(@PathVariable Integer courseId) {
        return ResponseEntity.ok(gradeService.getGradesForCourse(courseId));
    }
}
