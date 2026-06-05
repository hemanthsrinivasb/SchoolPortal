package com.example.example1.service;

import com.example.example1.model.*;
import com.example.example1.model.CampusIntervention.InterventionType;
import com.example.example1.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CampusMonitorService {

    private final PerformancePredictionService predictionService;
    private final NotificationService notificationService;
    private final CampusInterventionRepository interventionRepository;
    private final PersonRepository personRepository;
    private final ChatClient chatClient;

    // ── Morning scan: 7 AM weekdays ─────────────────────────────────────────
    @Scheduled(cron = "0 0 7 * * MON-FRI")
    public void morningAtRiskScan() {
        log.info("Campus monitor: running morning at-risk scan");
        triggerAtRiskScan();
    }

    // ── Evening admin report: 6 PM weekdays ─────────────────────────────────
    @Scheduled(cron = "0 0 18 * * MON-FRI")
    public void eveningAdminReport() {
        log.info("Campus monitor: generating evening admin report");
        LocalDateTime since = LocalDateTime.now().minusHours(24);
        List<CampusIntervention> todayInterventions = interventionRepository
                .findByCreatedAtAfterOrderByCreatedAtDesc(since);

        List<Map<String, Object>> atRisk = predictionService.detectAtRiskStudents();

        String summary;
        try {
            String prompt = """
                    Campus Daily Report:
                    - Interventions sent today: %d
                    - Students currently at risk: %d

                    Write a 2-sentence executive summary for the admin team about today's campus health.
                    Be concise and professional.
                    """.formatted(todayInterventions.size(), atRisk.size());
            summary = chatClient.prompt().user(prompt).call().content();
        } catch (Exception e) {
            summary = String.format("Today: %d interventions sent, %d students flagged at risk.",
                    todayInterventions.size(), atRisk.size());
        }

        notificationService.broadcastToRole("ADMIN",
                "Daily Campus Health Report",
                summary,
                Notification.NotificationType.INFO);
    }

    // ── Manual trigger (callable from controller) ────────────────────────────
    public Map<String, Object> triggerAtRiskScan() {
        List<Map<String, Object>> atRiskStudents = predictionService.detectAtRiskStudents();
        LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);
        int notified = 0;
        int skipped = 0;

        for (Map<String, Object> studentData : atRiskStudents) {
            Integer studentId = (Integer) studentData.get("studentId");
            Optional<Person> personOpt = personRepository.findById(studentId);
            if (personOpt.isEmpty()) continue;

            Person student = personOpt.get();
            // Skip if already sent an intervention in the last 7 days
            if (interventionRepository.existsByStudentAndCreatedAtAfter(student, sevenDaysAgo)) {
                skipped++;
                continue;
            }

            double attendance = ((Number) studentData.get("attendance")).doubleValue();
            double avgGrade   = ((Number) studentData.get("avgGrade")).doubleValue();
            String reason     = (String) studentData.get("primaryReason");

            InterventionType iType = determineType(avgGrade, attendance);

            String aiMessage;
            try {
                String prompt = """
                        You are a caring academic advisor. Write a short, encouraging message to %s who has %.1f%% attendance and %.1f%% average grade.
                        Be warm, specific, and include 2 actionable suggestions to help them improve.
                        Keep it under 100 words.
                        """.formatted(student.getName(), attendance, avgGrade);
                aiMessage = chatClient.prompt().user(prompt).call().content();
            } catch (Exception e) {
                aiMessage = String.format(
                        "Hi %s, we noticed your %s. Please reach out to your advisor for support. " +
                        "Consider attending extra sessions and reviewing your study plan.",
                        student.getName(), reason);
            }

            CampusIntervention intervention = new CampusIntervention();
            intervention.setStudent(student);
            intervention.setInterventionType(iType);
            intervention.setTriggerReason(reason);
            intervention.setAiMessage(aiMessage);
            interventionRepository.save(intervention);

            notificationService.createNotification(studentId,
                    "Academic Support Available",
                    aiMessage,
                    Notification.NotificationType.WARNING);
            notified++;
        }

        log.info("At-risk scan complete: {} notified, {} skipped (recent intervention)", notified, skipped);
        return Map.of(
                "scannedStudents", atRiskStudents.size(),
                "interventionsSent", notified,
                "skipped", skipped,
                "timestamp", LocalDateTime.now().toString()
        );
    }

    public List<Map<String, Object>> getTodayInterventions() {
        LocalDateTime since = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        return interventionRepository.findByCreatedAtAfterOrderByCreatedAtDesc(since)
                .stream().map(this::toMap).toList();
    }

    public List<Map<String, Object>> getInterventionsForStudent(int studentId) {
        Person student = personRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found: " + studentId));
        return interventionRepository.findByStudentOrderByCreatedAtDesc(student)
                .stream().map(this::toMap).toList();
    }

    public List<Map<String, Object>> getInterventionsForDate(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end   = date.plusDays(1).atStartOfDay();
        return interventionRepository.findByCreatedAtAfterOrderByCreatedAtDesc(start)
                .stream()
                .filter(i -> i.getCreatedAt().isBefore(end))
                .map(this::toMap).toList();
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private InterventionType determineType(double avgGrade, double attendance) {
        boolean lowGrade = avgGrade < 60;
        boolean lowAtt   = attendance < 75;
        if (lowGrade && lowAtt) return InterventionType.COMBINED;
        if (lowGrade)           return InterventionType.FAILING_GRADE;
        return InterventionType.LOW_ATTENDANCE;
    }

    private Map<String, Object> toMap(CampusIntervention i) {
        return Map.of(
                "id",               i.getId(),
                "studentName",      i.getStudent().getName(),
                "studentEmail",     i.getStudent().getEmail(),
                "interventionType", i.getInterventionType().name(),
                "triggerReason",    i.getTriggerReason(),
                "aiMessage",        i.getAiMessage(),
                "status",           i.getStatus().name(),
                "createdAt",        i.getCreatedAt().toString()
        );
    }
}
