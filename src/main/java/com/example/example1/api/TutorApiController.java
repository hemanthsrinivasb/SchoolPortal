package com.example.example1.api;

import com.example.example1.model.Person;
import com.example.example1.repository.PersonRepository;
import com.example.example1.repository.TutorSessionRepository;
import com.example.example1.service.TutorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tutor")
@RequiredArgsConstructor
@Tag(name = "AI Tutor", description = "Personalized AI tutoring — explanations, quizzes, and study plans")
public class TutorApiController {

    private final TutorService tutorService;
    private final PersonRepository personRepository;
    private final TutorSessionRepository tutorSessionRepository;

    @PostMapping("/explain")
    @Operation(summary = "Get an AI explanation for a topic",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, Object>> explain(
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        Person student = personRepository.readByEmail(userDetails.getUsername());
        String subject = (String) body.getOrDefault("subject", "General");
        String topic   = (String) body.getOrDefault("topic", "");
        return ResponseEntity.ok(tutorService.explainConcept(subject, topic, student));
    }

    @PostMapping("/quiz")
    @Operation(summary = "Generate a quiz for a topic",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, Object>> generateQuiz(
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        Person student = personRepository.readByEmail(userDetails.getUsername());
        String subject  = (String) body.getOrDefault("subject", "General");
        String topic    = (String) body.getOrDefault("topic", "");
        int count = Integer.parseInt(body.getOrDefault("numQuestions", "5").toString());
        return ResponseEntity.ok(tutorService.generateQuiz(subject, topic, count, student));
    }

    @PostMapping("/quiz/{sessionId}/submit")
    @Operation(summary = "Submit quiz answers and get evaluated results",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, Object>> submitQuiz(
            @PathVariable Long sessionId,
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        Person student = personRepository.readByEmail(userDetails.getUsername());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> answers =
                (List<Map<String, Object>>) body.getOrDefault("answers", List.of());
        return ResponseEntity.ok(tutorService.submitQuiz(sessionId, answers, student));
    }

    @PostMapping("/study-plan")
    @Operation(summary = "Generate a personalized study plan",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, Object>> studyPlan(
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        Person student  = personRepository.readByEmail(userDetails.getUsername());
        String examDate = (String) body.getOrDefault("examDate", "soon");
        return ResponseEntity.ok(tutorService.generateStudyPlan(student, examDate));
    }

    @GetMapping("/sessions")
    @Operation(summary = "Get tutor session history",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<Map<String, Object>>> getSessions(
            @AuthenticationPrincipal UserDetails userDetails) {
        Person student = personRepository.readByEmail(userDetails.getUsername());
        List<Map<String, Object>> history = tutorSessionRepository
                .findByStudentOrderByCreatedAtDesc(student).stream()
                .map(s -> Map.<String, Object>of(
                        "id",        s.getId(),
                        "subject",   s.getSubject()     != null ? s.getSubject()              : "",
                        "topic",     s.getTopic()       != null ? s.getTopic()                : "",
                        "type",      s.getSessionType() != null ? s.getSessionType().name()   : "",
                        "score",     s.getScore()       != null ? s.getScore()                : -1,
                        "createdAt", s.getCreatedAt()   != null ? s.getCreatedAt().toString() : ""
                ))
                .toList();
        return ResponseEntity.ok(history);
    }
}
