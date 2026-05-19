package com.example.example1.api;

import com.example.example1.model.*;
import com.example.example1.repository.*;
import com.example.example1.service.ExamAiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/exams")
@RequiredArgsConstructor
@Tag(name = "AI Exams", description = "AI-generated exams, submissions, AI grading, and plagiarism detection")
public class ExamApiController {

    private final ExamAiService examAiService;
    private final ExamRepository examRepository;
    private final ExamQuestionRepository questionRepository;
    private final ExamSubmissionRepository submissionRepository;
    private final PersonRepository personRepository;

    @PostMapping("/generate")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "AI-generate an exam for a course (ADMIN)",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, Object>> generateExam(@RequestBody Map<String, Object> body) {
        int courseId = Integer.parseInt(body.getOrDefault("courseId", "0").toString());
        String type  = (String) body.getOrDefault("type", "MCQ");
        int count    = Integer.parseInt(body.getOrDefault("numQuestions", "5").toString());
        String topic = (String) body.getOrDefault("topic", "General");

        Exam exam = examAiService.generateExam(courseId, type, count, topic);
        List<ExamQuestion> questions = questionRepository.findByExamOrderByIdAsc(exam);

        return ResponseEntity.ok(Map.of(
                "examId",        exam.getId(),
                "title",         exam.getTitle(),
                "status",        exam.getStatus().name(),
                "totalMarks",    exam.getTotalMarks(),
                "questionCount", questions.size(),
                "questions", questions.stream().map(q -> Map.of(
                        "id",            q.getId(),
                        "questionText",  q.getQuestionText()  != null ? q.getQuestionText()  : "",
                        "questionType",  q.getQuestionType().name(),
                        "options",       q.getOptions()       != null ? q.getOptions()       : "[]",
                        "correctAnswer", q.getCorrectAnswer() != null ? q.getCorrectAnswer() : "",
                        "marks",         q.getMarks()
                )).toList()
        ));
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Publish an exam (ADMIN)",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> publishExam(@PathVariable Long id) {
        examRepository.findById(id).ifPresent(exam -> {
            exam.setStatus(Exam.ExamStatus.PUBLISHED);
            examRepository.save(exam);
        });
        return ResponseEntity.ok().build();
    }

    @GetMapping("/published")
    @Operation(summary = "Get all published exams",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<Map<String, Object>>> getPublishedExams() {
        return ResponseEntity.ok(
                examRepository.findByStatus(Exam.ExamStatus.PUBLISHED).stream()
                        .map(e -> Map.<String, Object>of(
                                "id",              e.getId(),
                                "title",           e.getTitle(),
                                "course",          e.getCourse().getName(),
                                "examType",        e.getExamType().name(),
                                "durationMinutes", e.getDurationMinutes(),
                                "totalMarks",      e.getTotalMarks()
                        )).toList()
        );
    }

    @GetMapping("/{id}/questions")
    @Operation(summary = "Get questions for an exam",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<Map<String, Object>>> getQuestions(@PathVariable Long id) {
        Exam exam = examRepository.findById(id).orElseThrow();
        return ResponseEntity.ok(
                questionRepository.findByExamOrderByIdAsc(exam).stream()
                        .map(q -> Map.<String, Object>of(
                                "id",           q.getId(),
                                "questionText", q.getQuestionText() != null ? q.getQuestionText() : "",
                                "questionType", q.getQuestionType().name(),
                                "options",      q.getOptions()      != null ? q.getOptions()      : "[]",
                                "marks",        q.getMarks()
                        )).toList()
        );
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "Submit answers for an exam",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, Object>> submitExam(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        Exam exam     = examRepository.findById(id).orElseThrow();
        Person student = personRepository.readByEmail(userDetails.getUsername());
        if (submissionRepository.findByExamAndStudent(exam, student).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Already submitted"));
        }
        ExamSubmission sub = ExamSubmission.builder()
                .exam(exam).student(student)
                .answers(body.getOrDefault("answers", "[]").toString())
                .submittedAt(LocalDateTime.now()).build();
        submissionRepository.save(sub);
        return ResponseEntity.ok(Map.of("submissionId", sub.getId(), "status", "submitted"));
    }

    @PostMapping("/{id}/grade-all")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "AI-grade all submissions for an exam (ADMIN)",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<Map<String, Object>>> gradeAll(@PathVariable Long id) {
        Exam exam = examRepository.findById(id).orElseThrow();
        return ResponseEntity.ok(
                submissionRepository.findByExamOrderBySubmittedAtAsc(exam).stream()
                        .map(s -> examAiService.gradeSubmission(s.getId())).toList()
        );
    }

    @PostMapping("/{id}/plagiarism")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Run plagiarism detection on exam submissions (ADMIN)",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<Map<String, Object>>> detectPlagiarism(@PathVariable Long id) {
        return ResponseEntity.ok(examAiService.detectPlagiarism(id));
    }

    @GetMapping("/{id}/submissions")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all submissions for an exam (ADMIN)",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<Map<String, Object>>> getSubmissions(@PathVariable Long id) {
        Exam exam = examRepository.findById(id).orElseThrow();
        return ResponseEntity.ok(
                submissionRepository.findByExamOrderBySubmittedAtAsc(exam).stream()
                        .map(s -> Map.<String, Object>of(
                                "id",              s.getId(),
                                "student",         s.getStudent().getName(),
                                "aiScore",         s.getAiScore()         != null ? s.getAiScore()         : -1,
                                "maxScore",        exam.getTotalMarks(),
                                "plagiarismScore", s.getPlagiarismScore() != null ? s.getPlagiarismScore() : 0,
                                "submittedAt",     s.getSubmittedAt()     != null ? s.getSubmittedAt().toString() : ""
                        )).toList()
        );
    }

    @GetMapping("/my-submissions")
    @Operation(summary = "Get the current student's exam submissions",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<Map<String, Object>>> mySubmissions(
            @AuthenticationPrincipal UserDetails userDetails) {
        Person student = personRepository.readByEmail(userDetails.getUsername());
        return ResponseEntity.ok(
                submissionRepository.findByStudentOrderBySubmittedAtDesc(student).stream()
                        .map(s -> Map.<String, Object>of(
                                "id",          s.getId(),
                                "exam",        s.getExam().getTitle(),
                                "course",      s.getExam().getCourse().getName(),
                                "aiScore",     s.getAiScore()    != null ? s.getAiScore()    : -1,
                                "maxScore",    s.getExam().getTotalMarks(),
                                "aiFeedback",  s.getAiFeedback() != null ? s.getAiFeedback() : "",
                                "submittedAt", s.getSubmittedAt() != null ? s.getSubmittedAt().toString() : ""
                        )).toList()
        );
    }
}
