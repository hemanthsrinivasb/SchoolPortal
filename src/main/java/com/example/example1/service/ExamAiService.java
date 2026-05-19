package com.example.example1.service;

import com.example.example1.model.*;
import com.example.example1.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExamAiService {

    private final ChatClient chatClient;
    private final ExamRepository examRepository;
    private final ExamQuestionRepository questionRepository;
    private final ExamSubmissionRepository submissionRepository;
    private final CoursesRepository coursesRepository;

    public Exam generateExam(int courseId, String examTypeStr, int numQuestions, String topic) {
        Course course = coursesRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + courseId));

        Exam.ExamType examType = parseExamType(examTypeStr);
        String questionStyle = switch (examType) {
            case MCQ          -> "multiple-choice questions with 4 options each";
            case SHORT_ANSWER -> "short-answer questions";
            case MIXED        -> "a mix of MCQ and short-answer questions";
        };

        String prompt = """
                Generate %d %s for a %s exam on the topic "%s" in the course "%s".

                Return ONLY a JSON array (no markdown):
                [
                  {
                    "questionText": "...",
                    "questionType": "MCQ",
                    "options": ["A) ...", "B) ...", "C) ...", "D) ..."],
                    "correctAnswer": "A) ...",
                    "marks": 2
                  }
                ]
                For SHORT_ANSWER questions use questionType "SHORT_ANSWER" and empty options [].
                """.formatted(numQuestions, questionStyle, examType, topic, course.getName());

        String rawJson = callAI(prompt);

        Exam exam = Exam.builder()
                .course(course).title(topic + " — " + course.getName())
                .examType(examType).durationMinutes(numQuestions * 3).totalMarks(numQuestions * 2)
                .status(Exam.ExamStatus.DRAFT).build();
        examRepository.save(exam);

        List<ExamQuestion> questions = parseAndSaveQuestions(rawJson, exam);
        int total = questions.stream().mapToInt(ExamQuestion::getMarks).sum();
        if (total > 0) { exam.setTotalMarks(total); examRepository.save(exam); }
        return exam;
    }

    public Map<String, Object> gradeSubmission(Long submissionId) {
        ExamSubmission sub = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("Submission not found: " + submissionId));
        List<ExamQuestion> questions = questionRepository.findByExamOrderByIdAsc(sub.getExam());

        String prompt = """
                Grade this exam submission for "%s".

                Correct answers:
                %s

                Student answers (JSON): %s

                Evaluate how well the student answered. Return:
                TOTAL_SCORE: X
                MAX_SCORE: Y
                FEEDBACK: brief feedback text
                """.formatted(sub.getExam().getTitle(), buildQuestionsText(questions),
                sub.getAnswers() != null ? sub.getAnswers() : "[]");

        String aiResponse = callAI(prompt);
        int totalScore = (int) parseValue(aiResponse, "TOTAL_SCORE:", 0);
        int maxScore   = (int) parseValue(aiResponse, "MAX_SCORE:", sub.getExam().getTotalMarks());
        String feedback = extractAfter(aiResponse, "FEEDBACK:").trim();

        sub.setAiScore(totalScore);
        sub.setAiFeedback(feedback);
        submissionRepository.save(sub);

        return Map.of("submissionId", submissionId, "score", totalScore, "maxScore", maxScore, "feedback", feedback);
    }

    public List<Map<String, Object>> detectPlagiarism(Long examId) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new IllegalArgumentException("Exam not found: " + examId));
        List<ExamSubmission> subs = submissionRepository.findByExamOrderBySubmittedAtAsc(exam);
        List<Map<String, Object>> results = new ArrayList<>();

        for (int i = 0; i < subs.size(); i++) {
            for (int j = i + 1; j < subs.size(); j++) {
                ExamSubmission a = subs.get(i), b = subs.get(j);
                if (a.getAnswers() == null || b.getAnswers() == null) continue;
                int similarity = computeSimilarity(a.getAnswers(), b.getAnswers());
                if (similarity > 70) {
                    a.setPlagiarismScore(similarity);
                    b.setPlagiarismScore(similarity);
                    submissionRepository.save(a);
                    submissionRepository.save(b);
                    results.add(Map.of(
                            "student1",   a.getStudent().getName(),
                            "student2",   b.getStudent().getName(),
                            "similarity", similarity,
                            "flag",       similarity > 85 ? "HIGH" : "MEDIUM"
                    ));
                }
            }
        }
        return results;
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private String callAI(String prompt) {
        try {
            String r = chatClient.prompt().user(prompt).call().content();
            if (r != null && r.startsWith("```")) r = r.replaceAll("```[a-z]*\\s*", "").replaceAll("```\\s*", "").trim();
            return r != null ? r : "";
        } catch (Exception e) {
            log.warn("AI call failed: {}", e.getMessage());
            return "";
        }
    }

    private List<ExamQuestion> parseAndSaveQuestions(String json, Exam exam) {
        List<ExamQuestion> saved = new ArrayList<>();
        int start = json.indexOf('['), end = json.lastIndexOf(']');
        if (start < 0 || end < 0) return saved;
        String[] parts = json.substring(start + 1, end).split("\\},\\s*\\{");
        for (String part : parts) {
            if (!part.startsWith("{")) part = "{" + part;
            if (!part.endsWith("}")) part = part + "}";
            String qText = extractField(part, "questionText");
            if (qText.isBlank()) continue;
            ExamQuestion q = new ExamQuestion();
            q.setExam(exam);
            q.setQuestionText(qText);
            String qt = extractField(part, "questionType").toUpperCase();
            q.setQuestionType("SHORT_ANSWER".equals(qt) ? ExamQuestion.QuestionType.SHORT_ANSWER : ExamQuestion.QuestionType.MCQ);
            q.setOptions(extractArrayRaw(part, "options"));
            q.setCorrectAnswer(extractField(part, "correctAnswer"));
            q.setMarks(2);
            q.setAiGenerated(true);
            saved.add(questionRepository.save(q));
        }
        return saved;
    }

    private String buildQuestionsText(List<ExamQuestion> qs) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < qs.size(); i++) {
            sb.append(i + 1).append(". ").append(qs.get(i).getQuestionText())
              .append(" [Answer: ").append(qs.get(i).getCorrectAnswer()).append("]\n");
        }
        return sb.toString();
    }

    private int computeSimilarity(String a, String b) {
        int maxLen = Math.max(a.length(), b.length());
        if (maxLen == 0) return 100;
        return (int) ((1.0 - (double) levenshtein(a, b) / maxLen) * 100);
    }

    private int levenshtein(String a, String b) {
        int[] dp = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) dp[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int prev = dp[0]; dp[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int temp = dp[j];
                dp[j] = a.charAt(i - 1) == b.charAt(j - 1) ? prev : 1 + Math.min(prev, Math.min(dp[j], dp[j - 1]));
                prev = temp;
            }
        }
        return dp[b.length()];
    }

    private Exam.ExamType parseExamType(String s) {
        try { return Exam.ExamType.valueOf(s.toUpperCase()); } catch (Exception e) { return Exam.ExamType.MCQ; }
    }

    private double parseValue(String text, String prefix, double fallback) {
        int idx = text.indexOf(prefix);
        if (idx < 0) return fallback;
        String num = text.substring(idx + prefix.length()).trim().split("[\\s\\n]")[0].replaceAll("[^0-9.]", "");
        try { return Double.parseDouble(num); } catch (Exception e) { return fallback; }
    }

    private String extractAfter(String text, String prefix) {
        int idx = text.indexOf(prefix);
        return idx < 0 ? "" : text.substring(idx + prefix.length());
    }

    private String extractField(String json, String field) {
        String key = "\"" + field + "\"";
        int idx = json.indexOf(key);
        if (idx < 0) return "";
        int colon = json.indexOf(':', idx + key.length());
        if (colon < 0) return "";
        int sq = json.indexOf('"', colon + 1);
        if (sq < 0) return "";
        int end = sq + 1;
        while (end < json.length() && (json.charAt(end) != '"' || json.charAt(end - 1) == '\\')) end++;
        return end < json.length() ? json.substring(sq + 1, end) : "";
    }

    private String extractArrayRaw(String json, String field) {
        String key = "\"" + field + "\"";
        int idx = json.indexOf(key);
        if (idx < 0) return "[]";
        int start = json.indexOf('[', idx), end = json.indexOf(']', start);
        return (start >= 0 && end >= 0) ? json.substring(start, end + 1) : "[]";
    }
}
