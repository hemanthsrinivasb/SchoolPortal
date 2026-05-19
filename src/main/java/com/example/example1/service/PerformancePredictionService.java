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
public class PerformancePredictionService {

    private final ChatClient chatClient;
    private final GradeRepository gradeRepository;
    private final AttendanceRepository attendanceRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final PersonRepository personRepository;
    private final PerformanceReportRepository reportRepository;

    public Map<String, Object> predictGpa(Person student) {
        List<Grade> grades = gradeRepository.findByStudentOrderByCreatedAtDesc(student);
        Double avgPct = gradeRepository.averagePercentageByStudent(student);
        long present = attendanceRepository.countPresentByStudent(student);
        long total   = attendanceRepository.countTotalByStudent(student);
        double attPct = total > 0 ? (double) present / total * 100 : 0;
        List<AssignmentSubmission> subs = submissionRepository.findByStudentOrderBySubmittedAtDesc(student);

        String prompt = """
                Student Academic Metrics:
                - Total Grades Recorded: %d
                - Average Grade Percentage: %.1f%%
                - Attendance Rate: %.1f%% (%d/%d classes)
                - Assignments Submitted: %d

                Based on these metrics, provide:
                1. Predicted GPA (0.0–10.0 scale)
                2. Confidence level (0–100)
                3. Risk level (LOW/MEDIUM/HIGH/CRITICAL)
                4. Top 3 risk factors
                5. Top 3 recommendations

                Respond in this exact format:
                PREDICTED_GPA: X.X
                CONFIDENCE: XX
                RISK_LEVEL: LEVEL
                RISK_FACTORS:
                - factor1
                - factor2
                - factor3
                RECOMMENDATIONS:
                - rec1
                - rec2
                - rec3
                """.formatted(grades.size(), avgPct != null ? avgPct : 0, attPct, present, total, subs.size());

        String aiResponse = "";
        try {
            aiResponse = chatClient.prompt().user(prompt).call().content();
        } catch (Exception e) {
            log.warn("GPA prediction AI failed: {}", e.getMessage());
        }

        double predictedGpa = parseDouble(aiResponse, "PREDICTED_GPA:", 5.0);
        int confidence = (int) parseDouble(aiResponse, "CONFIDENCE:", 60);
        String riskStr = extractLine(aiResponse, "RISK_LEVEL:");
        PerformanceReport.RiskLevel risk = parseRisk(riskStr);

        PerformanceReport report = PerformanceReport.builder()
                .student(student).predictedGpa(predictedGpa).riskLevel(risk).reportJson(aiResponse).build();
        reportRepository.save(report);

        return Map.of(
                "predictedGpa",  predictedGpa,
                "confidence",    confidence,
                "riskLevel",     risk.name(),
                "attendancePct", Math.round(attPct * 10.0) / 10.0,
                "avgGradePct",   avgPct != null ? Math.round(avgPct * 10.0) / 10.0 : 0,
                "fullReport",    aiResponse
        );
    }

    public List<Map<String, Object>> detectAtRiskStudents() {
        List<Person> students = personRepository.findAll().stream()
                .filter(p -> p.getRoles() != null && "STUDENT".equals(p.getRoles().getRoleName()))
                .toList();

        List<Map<String, Object>> atRisk = new ArrayList<>();
        for (Person student : students) {
            Double avgPct = gradeRepository.averagePercentageByStudent(student);
            long present  = attendanceRepository.countPresentByStudent(student);
            long total    = attendanceRepository.countTotalByStudent(student);
            double att    = total > 0 ? (double) present / total * 100 : 100;
            boolean isAtRisk = (avgPct != null && avgPct < 60) || att < 75;
            if (isAtRisk) {
                int riskScore = calcRiskScore(avgPct, att);
                atRisk.add(Map.of(
                        "studentId",    student.getPersonId(),
                        "name",         student.getName(),
                        "email",        student.getEmail(),
                        "avgGrade",     avgPct != null ? Math.round(avgPct * 10.0) / 10.0 : 0.0,
                        "attendance",   Math.round(att * 10.0) / 10.0,
                        "riskScore",    riskScore,
                        "primaryReason", buildReason(avgPct, att)
                ));
            }
        }
        atRisk.sort((a, b) -> (Integer) b.get("riskScore") - (Integer) a.get("riskScore"));
        return atRisk;
    }

    public List<Map<String, Object>> predictWeakSubjects(Person student) {
        List<Grade> grades = gradeRepository.findByStudentOrderByCreatedAtDesc(student);
        Map<String, List<Double>> courseScores = new LinkedHashMap<>();
        Map<String, String> courseNames = new LinkedHashMap<>();
        for (Grade g : grades) {
            String key = String.valueOf(g.getCourse().getCourseId());
            courseNames.put(key, g.getCourse().getName());
            courseScores.computeIfAbsent(key, k -> new ArrayList<>())
                    .add((g.getScore() / g.getMaxScore()) * 100);
        }

        List<Map<String, Object>> risks = new ArrayList<>();
        for (Map.Entry<String, List<Double>> entry : courseScores.entrySet()) {
            List<Double> scores = entry.getValue();
            double avg = scores.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            String trend = scores.size() > 1
                    ? (scores.get(0) < scores.get(scores.size() - 1) ? "IMPROVING" : "DECLINING")
                    : "STABLE";
            String urgency = avg < 50 ? "HIGH" : avg < 70 ? "MEDIUM" : "LOW";
            risks.add(Map.of(
                    "courseId",  entry.getKey(),
                    "course",    courseNames.get(entry.getKey()),
                    "avgScore",  Math.round(avg * 10.0) / 10.0,
                    "trend",     trend,
                    "urgency",   urgency,
                    "examCount", scores.size()
            ));
        }
        risks.sort((a, b) -> Double.compare((Double) a.get("avgScore"), (Double) b.get("avgScore")));
        return risks;
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private int calcRiskScore(Double avgPct, double att) {
        int score = 0;
        if (avgPct != null) { if (avgPct < 40) score += 50; else if (avgPct < 60) score += 30; }
        if (att < 50) score += 50; else if (att < 75) score += 20;
        return Math.min(score, 100);
    }

    private String buildReason(Double avgPct, double att) {
        if (avgPct != null && avgPct < 60 && att < 75) return "Low grades + poor attendance";
        if (att < 75) return "Low attendance (" + Math.round(att) + "%)";
        return "Low grades (" + (avgPct != null ? Math.round(avgPct) : 0) + "%)";
    }

    private double parseDouble(String text, String prefix, double fallback) {
        int idx = text.indexOf(prefix);
        if (idx < 0) return fallback;
        String rest = text.substring(idx + prefix.length()).trim();
        String num  = rest.split("[\\s\\n]")[0].replaceAll("[^0-9.]", "");
        try { return Double.parseDouble(num); } catch (Exception e) { return fallback; }
    }

    private String extractLine(String text, String prefix) {
        int idx = text.indexOf(prefix);
        if (idx < 0) return "";
        int end = text.indexOf('\n', idx);
        return text.substring(idx + prefix.length(), end < 0 ? text.length() : end).trim();
    }

    private PerformanceReport.RiskLevel parseRisk(String s) {
        try { return PerformanceReport.RiskLevel.valueOf(s.toUpperCase()); }
        catch (Exception e) { return PerformanceReport.RiskLevel.MEDIUM; }
    }
}
