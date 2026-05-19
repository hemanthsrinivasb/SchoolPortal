package com.example.example1.api;

import com.example.example1.model.Person;
import com.example.example1.repository.PersonRepository;
import com.example.example1.service.PerformancePredictionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/predictions")
@RequiredArgsConstructor
@Tag(name = "AI Predictions", description = "AI-powered academic performance prediction and at-risk detection")
public class PerformancePredictionApiController {

    private final PerformancePredictionService predictionService;
    private final PersonRepository personRepository;

    @GetMapping("/my-gpa")
    @Operation(summary = "Get AI GPA prediction for the current student",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, Object>> myGpa(
            @AuthenticationPrincipal UserDetails userDetails) {
        Person student = personRepository.readByEmail(userDetails.getUsername());
        return ResponseEntity.ok(predictionService.predictGpa(student));
    }

    @GetMapping("/my-risks")
    @Operation(summary = "Get weak subject predictions for the current student",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<Map<String, Object>>> myRisks(
            @AuthenticationPrincipal UserDetails userDetails) {
        Person student = personRepository.readByEmail(userDetails.getUsername());
        return ResponseEntity.ok(predictionService.predictWeakSubjects(student));
    }

    @GetMapping("/at-risk-students")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all at-risk students (ADMIN)",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<Map<String, Object>>> atRiskStudents() {
        return ResponseEntity.ok(predictionService.detectAtRiskStudents());
    }

    @PostMapping("/generate/{studentId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Force regenerate a student's prediction report (ADMIN)",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, Object>> generateForStudent(
            @PathVariable Integer studentId) {
        Person student = personRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found: " + studentId));
        return ResponseEntity.ok(predictionService.predictGpa(student));
    }
}
