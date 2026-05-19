package com.example.example1.api;

import com.example.example1.model.Assignment;
import com.example.example1.model.AssignmentSubmission;
import com.example.example1.service.AssignmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/assignments")
@RequiredArgsConstructor
@Tag(name = "Assignments", description = "Assignment creation, submission, and grading")
@SecurityRequirement(name = "bearerAuth")
public class AssignmentApiController {

    private final AssignmentService assignmentService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new assignment for a course (Admin only)")
    public ResponseEntity<Assignment> createAssignment(
            @RequestParam Integer courseId,
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String dueDate,
            @RequestParam(required = false) Integer maxScore) {
        LocalDateTime due = dueDate != null ? LocalDateTime.parse(dueDate) : null;
        return ResponseEntity.ok(assignmentService.createAssignment(courseId, title, description, due, maxScore));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update assignment status: DRAFT | PUBLISHED | CLOSED (Admin only)")
    public ResponseEntity<Assignment> updateStatus(
            @PathVariable Long id,
            @RequestParam Assignment.AssignmentStatus status) {
        return ResponseEntity.ok(assignmentService.updateStatus(id, status));
    }

    @GetMapping("/course/{courseId}")
    @Operation(summary = "List assignments for a course")
    public ResponseEntity<List<Assignment>> getByCourse(@PathVariable Integer courseId) {
        return ResponseEntity.ok(assignmentService.getAssignmentsForCourse(courseId));
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "Submit an assignment (authenticated student)")
    public ResponseEntity<AssignmentSubmission> submit(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        Integer studentId = Integer.parseInt(body.get("studentId"));
        String content = body.getOrDefault("content", "");
        return ResponseEntity.ok(assignmentService.submit(id, studentId, content));
    }

    @PatchMapping("/submissions/{submissionId}/grade")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Grade a submission (Admin only)")
    public ResponseEntity<AssignmentSubmission> gradeSubmission(
            @PathVariable Long submissionId,
            @RequestParam Integer score,
            @RequestParam(required = false) String feedback) {
        return ResponseEntity.ok(assignmentService.gradeSubmission(submissionId, score, feedback));
    }

    @GetMapping("/{id}/submissions")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all submissions for an assignment (Admin only)")
    public ResponseEntity<List<AssignmentSubmission>> getSubmissions(@PathVariable Long id) {
        return ResponseEntity.ok(assignmentService.getSubmissionsForAssignment(id));
    }

    @GetMapping("/submissions/student/{studentId}")
    @Operation(summary = "List all submissions by a student")
    public ResponseEntity<List<AssignmentSubmission>> getStudentSubmissions(@PathVariable Integer studentId) {
        return ResponseEntity.ok(assignmentService.getSubmissionsForStudent(studentId));
    }
}
