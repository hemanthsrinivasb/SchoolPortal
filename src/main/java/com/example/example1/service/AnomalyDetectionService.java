package com.example.example1.service;

import com.example.example1.model.*;
import com.example.example1.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnomalyDetectionService {

    private final AnomalyReportRepository anomalyReportRepository;
    private final GradeRepository gradeRepository;
    private final AttendanceRepository attendanceRepository;
    private final PersonRepository personRepository;
    private final ChatClient chatClient;

    // ── Weekly Sunday 2 AM automated scan ────────────────────────────────────
    @Scheduled(cron = "0 0 2 * * SUN")
    public void weeklyAutomatedScan() {
        log.info("Anomaly detection: running weekly Sunday scan");
        runFullScan();
    }

    public Map<String, Object> runFullScan() {
        int gradeDrop      = detectGradeDrops();
        int attendanceFraud = detectAttendanceFraud();
        int gradingOutliers = detectGradingOutliers();

        return Map.of(
                "gradeDrops",       gradeDrop,
                "attendanceFlags",  attendanceFraud,
                "gradingOutliers",  gradingOutliers,
                "totalDetected",    gradeDrop + attendanceFraud + gradingOutliers,
                "scannedAt",        java.time.LocalDateTime.now().toString()
        );
    }

    // ── Grade drops > 25 points between consecutive grades ───────────────────
    private int detectGradeDrops() {
        List<Person> students = getStudents();
        int count = 0;
        for (Person student : students) {
            List<Grade> grades = gradeRepository.findByStudentOrderByCreatedAtDesc(student);
            if (grades.size() < 2) continue;

            Map<String, List<Grade>> byCourse = grades.stream()
                    .collect(Collectors.groupingBy(g -> String.valueOf(g.getCourse().getCourseId())));

            for (Map.Entry<String, List<Grade>> entry : byCourse.entrySet()) {
                List<Grade> courseGrades = entry.getValue();
                if (courseGrades.size() < 2) continue;
                double recent = pct(courseGrades.get(0));
                double prev   = pct(courseGrades.get(courseGrades.size() - 1));
                if (prev - recent >= 25) {
                    String course = courseGrades.get(0).getCourse().getName();
                    String desc = String.format("Student %s dropped %.1f%% to %.1f%% in %s",
                            student.getName(), prev, recent, course);
                    String aiExpl = askAI(String.format(
                            "Student scored %.1f%% then %.1f%% in %s. Suggest 3 possible reasons and 2 interventions.",
                            prev, recent, course));
                    saveReport(AnomalyReport.AnomalyType.GRADE_DROP,
                            "Student:" + student.getPersonId(), desc, AnomalyReport.Severity.HIGH, aiExpl);
                    count++;
                }
            }
        }
        return count;
    }

    // ── 100% attendance over 30+ days (statistically unlikely) ───────────────
    private int detectAttendanceFraud() {
        LocalDate thirtyDaysAgo = LocalDate.now().minusDays(30);
        List<Attendance> recentRecords = attendanceRepository.findByDateBetween(thirtyDaysAgo, LocalDate.now());

        // Group by student
        Map<Integer, List<Attendance>> byStudent = recentRecords.stream()
                .collect(Collectors.groupingBy(a -> a.getStudent().getPersonId()));

        int count = 0;
        for (Map.Entry<Integer, List<Attendance>> entry : byStudent.entrySet()) {
            List<Attendance> records = entry.getValue();
            if (records.size() < 30) continue;
            long presentCount = records.stream()
                    .filter(a -> a.getStatus() == Attendance.AttendanceStatus.PRESENT).count();
            if (presentCount == records.size()) {
                Person student = records.get(0).getStudent();
                String desc = String.format("Student %s has perfect attendance (%d/%d) over 30+ days — statistically unusual.",
                        student.getName(), presentCount, records.size());
                String aiExpl = askAI("A student shows 100% attendance over 30 consecutive days. Is this an anomaly? What might cause it?");
                saveReport(AnomalyReport.AnomalyType.ATTENDANCE_FRAUD,
                        "Student:" + student.getPersonId(), desc, AnomalyReport.Severity.MEDIUM, aiExpl);
                count++;
            }
        }
        return count;
    }

    // ── Grading outliers: teacher avg > 92% or < 40% across 10+ grades ───────
    private int detectGradingOutliers() {
        List<Grade> allGrades = gradeRepository.findAll();
        Map<String, List<Double>> byTeacher = new HashMap<>();

        // Use semester+academicYear as proxy for teacher (no direct teacher-grade link)
        // Group by grade string pattern (A+, F, etc.) as a heuristic
        // Since Timetable has teacherName, we group grades by course->timetable->teacherName
        Map<String, List<Grade>> byCourse = allGrades.stream()
                .filter(g -> g.getCourse() != null)
                .collect(Collectors.groupingBy(g -> g.getCourse().getName()));

        int count = 0;
        for (Map.Entry<String, List<Grade>> entry : byCourse.entrySet()) {
            List<Grade> courseGrades = entry.getValue();
            if (courseGrades.size() < 10) continue;
            double avg = courseGrades.stream()
                    .mapToDouble(this::pct).average().orElse(0);

            if (avg > 92 || avg < 40) {
                AnomalyReport.Severity severity = (avg < 25 || avg > 98) ?
                        AnomalyReport.Severity.HIGH : AnomalyReport.Severity.MEDIUM;
                String desc = String.format("Course '%s' has average grade of %.1f%% across %d students.",
                        entry.getKey(), avg, courseGrades.size());
                String aiExpl = askAI(String.format(
                        "A course has an average grade of %.1f%% across %d students. Is this a grading anomaly? Explain.",
                        avg, courseGrades.size()));
                saveReport(AnomalyReport.AnomalyType.GRADING_OUTLIER,
                        "Course:" + entry.getKey(), desc, severity, aiExpl);
                count++;
            }
        }
        return count;
    }

    // ── Public API methods ────────────────────────────────────────────────────

    public List<Map<String, Object>> getUnresolvedReports(String severity) {
        List<AnomalyReport> reports;
        if (severity != null && !severity.isBlank()) {
            try {
                reports = anomalyReportRepository.findBySeverityAndResolvedFalse(
                        AnomalyReport.Severity.valueOf(severity.toUpperCase()));
            } catch (Exception e) {
                reports = anomalyReportRepository.findByResolvedFalseOrderByCreatedAtDesc();
            }
        } else {
            reports = anomalyReportRepository.findByResolvedFalseOrderByCreatedAtDesc();
        }
        return reports.stream().map(this::toMap).toList();
    }

    public Map<String, Object> resolveReport(Long id) {
        AnomalyReport report = anomalyReportRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Anomaly report not found: " + id));
        report.setResolved(true);
        anomalyReportRepository.save(report);
        return Map.of("id", id, "resolved", true);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private List<Person> getStudents() {
        return personRepository.findAll().stream()
                .filter(p -> p.getRoles() != null && "STUDENT".equals(p.getRoles().getRoleName()))
                .toList();
    }

    private double pct(Grade g) {
        return g.getMaxScore() > 0 ? (g.getScore() / g.getMaxScore()) * 100 : 0;
    }

    private String askAI(String prompt) {
        try {
            return chatClient.prompt().user(prompt).call().content();
        } catch (Exception e) {
            log.warn("Anomaly AI explanation failed: {}", e.getMessage());
            return "AI explanation unavailable.";
        }
    }

    private void saveReport(AnomalyReport.AnomalyType type, String subject,
                            String desc, AnomalyReport.Severity severity, String aiExpl) {
        AnomalyReport r = new AnomalyReport();
        r.setAnomalyType(type);
        r.setSubjectEntity(subject);
        r.setDescription(desc);
        r.setSeverity(severity);
        r.setAiExplanation(aiExpl);
        anomalyReportRepository.save(r);
    }

    private Map<String, Object> toMap(AnomalyReport r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id",            r.getId());
        m.put("anomalyType",   r.getAnomalyType().name());
        m.put("subjectEntity", r.getSubjectEntity());
        m.put("description",   r.getDescription());
        m.put("severity",      r.getSeverity().name());
        m.put("aiExplanation", r.getAiExplanation() != null ? r.getAiExplanation() : "");
        m.put("resolved",      r.isResolved());
        m.put("createdAt",     r.getCreatedAt().toString());
        return m;
    }
}
