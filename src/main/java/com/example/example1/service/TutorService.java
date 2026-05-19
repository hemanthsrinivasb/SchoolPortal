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
public class TutorService {

    private final ChatClient chatClient;
    private final TutorSessionRepository tutorSessionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final GradeRepository gradeRepository;

    public Map<String, Object> explainConcept(String subject, String topic, Person student) {
        Double avgPct = gradeRepository.averagePercentageByStudent(student);
        String gradeCtx = avgPct != null ? String.format("%.1f%%", avgPct) : "unknown";

        String prompt = """
                You are a personalized AI tutor. A student with an average grade of %s needs help with:
                Subject: %s
                Topic: %s

                Provide a clear, engaging explanation with:
                1. A simple definition
                2. Key concepts (3-4 bullet points)
                3. A practical example or analogy
                4. A quick summary

                Use plain text formatting.
                """.formatted(gradeCtx, subject, topic);

        String explanation;
        try {
            explanation = chatClient.prompt().user(prompt).call().content();
        } catch (Exception e) {
            log.warn("Tutor explanation failed: {}", e.getMessage());
            explanation = "Explanation unavailable. Please try again.";
        }

        TutorSession session = TutorSession.builder()
                .student(student).subject(subject).topic(topic)
                .sessionType(TutorSession.SessionType.EXPLANATION).build();
        tutorSessionRepository.save(session);

        return Map.of("explanation", explanation, "subject", subject, "topic", topic, "sessionId", session.getId());
    }

    public Map<String, Object> generateQuiz(String subject, String topic, int numQuestions, Person student) {
        String prompt = """
                Generate %d multiple-choice quiz questions about "%s" in %s.

                Return ONLY a JSON array (no markdown, no explanation):
                [
                  {
                    "question": "...",
                    "options": ["A) ...", "B) ...", "C) ...", "D) ..."],
                    "correctAnswer": "A",
                    "explanation": "..."
                  }
                ]
                """.formatted(numQuestions, topic, subject);

        List<Map<String, Object>> questions = new ArrayList<>();
        try {
            String raw = callAI(prompt);
            int start = raw.indexOf('['), end = raw.lastIndexOf(']');
            if (start >= 0 && end > start) questions = parseQuizJson(raw.substring(start, end + 1));
        } catch (Exception e) {
            log.warn("Quiz generation failed: {}", e.getMessage());
        }

        TutorSession session = TutorSession.builder()
                .student(student).subject(subject).topic(topic)
                .sessionType(TutorSession.SessionType.QUIZ)
                .totalQuestions(questions.size()).build();
        tutorSessionRepository.save(session);

        for (Map<String, Object> q : questions) {
            QuizAttempt attempt = new QuizAttempt();
            attempt.setSession(session);
            attempt.setQuestion(str(q, "question"));
            attempt.setOptions(listToString(q, "options"));
            attempt.setCorrectAnswer(str(q, "correctAnswer"));
            attempt.setExplanation(str(q, "explanation"));
            quizAttemptRepository.save(attempt);
        }

        return Map.of("sessionId", session.getId(), "subject", subject, "topic", topic, "questions", questions);
    }

    public Map<String, Object> submitQuiz(Long sessionId, List<Map<String, Object>> answers, Person student) {
        TutorSession session = tutorSessionRepository.findByIdAndStudent(sessionId, student)
                .orElseThrow(() -> new IllegalArgumentException("Session not found"));
        List<QuizAttempt> attempts = quizAttemptRepository.findBySessionOrderByIdAsc(session);
        int correct = 0;

        for (int i = 0; i < Math.min(answers.size(), attempts.size()); i++) {
            QuizAttempt attempt = attempts.get(i);
            String studentAnswer = str(answers.get(i), "answer");
            attempt.setStudentAnswer(studentAnswer);
            boolean isCorrect = studentAnswer != null
                    && studentAnswer.trim().equalsIgnoreCase(attempt.getCorrectAnswer() != null ? attempt.getCorrectAnswer().trim() : "");
            attempt.setCorrect(isCorrect);
            if (isCorrect) correct++;
            quizAttemptRepository.save(attempt);
        }

        int score = attempts.isEmpty() ? 0 : (int) Math.round((double) correct / attempts.size() * 100);
        session.setScore(score);
        tutorSessionRepository.save(session);

        List<Map<String, Object>> results = new ArrayList<>();
        for (QuizAttempt a : attempts) {
            results.add(Map.of(
                    "question",      a.getQuestion()      != null ? a.getQuestion()      : "",
                    "correctAnswer", a.getCorrectAnswer() != null ? a.getCorrectAnswer() : "",
                    "studentAnswer", a.getStudentAnswer() != null ? a.getStudentAnswer() : "",
                    "correct",       a.isCorrect(),
                    "explanation",   a.getExplanation()   != null ? a.getExplanation()   : ""
            ));
        }
        return Map.of("score", score, "correct", correct, "total", attempts.size(), "results", results);
    }

    public Map<String, Object> generateStudyPlan(Person student, String examDate) {
        List<Grade> grades = gradeRepository.findByStudentOrderByCreatedAtDesc(student);
        Map<String, Double> subjectAvg = new LinkedHashMap<>();
        for (Grade g : grades) {
            String course = g.getCourse().getName();
            double pct = (g.getScore() / g.getMaxScore()) * 100;
            subjectAvg.merge(course, pct, (a, b) -> (a + b) / 2);
        }

        StringBuilder weak = new StringBuilder();
        subjectAvg.entrySet().stream()
                .filter(e -> e.getValue() < 70)
                .forEach(e -> weak.append("- ").append(e.getKey())
                        .append(" (avg: ").append(String.format("%.1f", e.getValue())).append("%)\n"));

        String prompt = """
                Create a detailed study plan for a student with exam on %s.
                Weak subjects:
                %s

                Generate a day-by-day schedule covering all weak subjects.
                Include daily goals, time estimates per subject, and study tips.
                """.formatted(examDate, weak.isEmpty() ? "- All subjects performing well" : weak);

        String plan;
        try {
            plan = chatClient.prompt().user(prompt).call().content();
        } catch (Exception e) {
            log.warn("Study plan generation failed: {}", e.getMessage());
            plan = "Study plan unavailable. Please try again.";
        }

        TutorSession session = TutorSession.builder()
                .student(student).subject("All Subjects").topic("Exam Preparation")
                .sessionType(TutorSession.SessionType.STUDY_PLAN).build();
        tutorSessionRepository.save(session);

        return Map.of("plan", plan, "examDate", examDate, "sessionId", session.getId());
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private String callAI(String prompt) {
        String r = chatClient.prompt().user(prompt).call().content();
        if (r != null && r.startsWith("```")) {
            r = r.replaceAll("```[a-z]*\\s*", "").replaceAll("```\\s*", "").trim();
        }
        return r != null ? r : "";
    }

    private List<Map<String, Object>> parseQuizJson(String json) {
        List<Map<String, Object>> questions = new ArrayList<>();
        String inner = json.substring(1, json.length() - 1);
        String[] parts = inner.split("\\},\\s*\\{");
        for (String part : parts) {
            if (!part.startsWith("{")) part = "{" + part;
            if (!part.endsWith("}")) part = part + "}";
            Map<String, Object> q = new LinkedHashMap<>();
            q.put("question",      extractField(part, "question"));
            q.put("correctAnswer", extractField(part, "correctAnswer"));
            q.put("explanation",   extractField(part, "explanation"));
            q.put("options",       extractArrayList(part, "options"));
            if (!q.get("question").toString().isBlank()) questions.add(q);
        }
        return questions;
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

    private List<String> extractArrayList(String json, String field) {
        String key = "\"" + field + "\"";
        int idx = json.indexOf(key);
        if (idx < 0) return List.of();
        int start = json.indexOf('[', idx);
        int end   = json.indexOf(']', start);
        if (start < 0 || end < 0) return List.of();
        List<String> result = new ArrayList<>();
        for (String item : json.substring(start + 1, end).split(",")) {
            String cleaned = item.trim().replaceAll("^[\"']|[\"']$", "");
            if (!cleaned.isBlank()) result.add(cleaned);
        }
        return result;
    }

    private String listToString(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v != null ? v.toString() : "[]";
    }

    private String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v != null ? v.toString() : "";
    }
}
