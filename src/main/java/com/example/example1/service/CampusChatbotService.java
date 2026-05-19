package com.example.example1.service;

import com.example.example1.model.Assignment;
import com.example.example1.model.Timetable;
import com.example.example1.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CampusChatbotService {

    private final ChatClient chatClient;
    private final PersonRepository personRepository;
    private final AttendanceRepository attendanceRepository;
    private final GradeRepository gradeRepository;
    private final AssignmentRepository assignmentRepository;
    private final TimetableRepository timetableRepository;
    private final NotificationRepository notificationRepository;
    private final ContactRepository contactRepository;

    @Value("classpath:student_chat_prompt.txt")
    private Resource studentPrompt;

    @Value("classpath:admin_chat_prompt.txt")
    private Resource adminPrompt;

    public String chat(String userMessage, Integer personId, String role) {
        String context = buildContext(personId, role);
        String systemPrompt = loadPrompt(role);
        String fullPrompt = systemPrompt + "\n\n[CAMPUS DATA]\n" + context + "\n\n[STUDENT QUESTION]\n" + userMessage;

        try {
            return chatClient.prompt()
                    .user(fullPrompt)
                    .call()
                    .content();
        } catch (Exception e) {
            log.warn("AI chat failed: {}", e.getMessage());
            return "Sorry, the AI assistant is temporarily unavailable. Please try again later.";
        }
    }

    private String buildContext(Integer personId, String role) {
        if ("ADMIN".equalsIgnoreCase(role)) {
            return buildAdminContext();
        }
        return buildStudentContext(personId);
    }

    private String buildStudentContext(Integer personId) {
        var person = personRepository.findById(personId).orElse(null);
        if (person == null) return "No student data found.";

        StringBuilder sb = new StringBuilder();
        sb.append("Student: ").append(person.getName()).append("\n\n");

        // Today's timetable
        String todayName = LocalDate.now().getDayOfWeek()
                .getDisplayName(TextStyle.SHORT, Locale.ENGLISH).toUpperCase().substring(0, 3);
        try {
            Timetable.DayOfWeek today = Timetable.DayOfWeek.valueOf(todayName);
            var todayClasses = timetableRepository.findByDayOfWeekOrderByStartTimeAsc(today);
            if (!todayClasses.isEmpty()) {
                sb.append("TODAY'S CLASSES:\n");
                todayClasses.forEach(t -> sb.append("  - ")
                        .append(t.getCourse().getName()).append(" | ")
                        .append(t.getStartTime()).append("–").append(t.getEndTime())
                        .append(" | Room: ").append(t.getRoom() != null ? t.getRoom() : "TBD").append("\n"));
            }
        } catch (IllegalArgumentException ignored) { }

        // Attendance summary
        long present = attendanceRepository.countPresentByStudent(person);
        long total   = attendanceRepository.countTotalByStudent(person);
        if (total > 0) {
            double pct = (present * 100.0) / total;
            sb.append("\nATTENDANCE: ").append(String.format("%.1f%%", pct))
              .append(" (").append(present).append("/").append(total).append(" classes)\n");
        }

        // Recent grades
        var grades = gradeRepository.findByStudentOrderByCreatedAtDesc(person);
        if (!grades.isEmpty()) {
            sb.append("\nRECENT GRADES:\n");
            grades.stream().limit(5).forEach(g -> sb.append("  - ")
                    .append(g.getCourse().getName()).append(" | ")
                    .append(g.getExamType()).append(" | ")
                    .append(g.getScore()).append("/").append(g.getMaxScore())
                    .append(" (").append(g.getGrade()).append(")\n"));
        }

        // Upcoming assignments
        var upcoming = assignmentRepository.findByDueDateBeforeAndStatus(
                LocalDateTime.now().plusDays(7), Assignment.AssignmentStatus.PUBLISHED);
        if (!upcoming.isEmpty()) {
            sb.append("\nUPCOMING ASSIGNMENTS (next 7 days):\n");
            upcoming.forEach(a -> sb.append("  - ")
                    .append(a.getCourse().getName()).append(": ")
                    .append(a.getTitle()).append(" | Due: ").append(a.getDueDate()).append("\n"));
        }

        // Unread notifications
        var unread = notificationRepository.findByRecipientAndReadFalseOrderBySentAtDesc(person);
        if (!unread.isEmpty()) {
            sb.append("\nUNREAD NOTIFICATIONS: ").append(unread.size()).append("\n");
            unread.stream().limit(3).forEach(n -> sb.append("  - [")
                    .append(n.getType()).append("] ").append(n.getTitle()).append("\n"));
        }

        return sb.toString();
    }

    private String buildAdminContext() {
        long totalStudents = personRepository.count();
        long openContacts  = contactRepository.findByStatus("OPEN").spliterator().getExactSizeIfKnown();

        // Attendance trend last 7 days
        var recent = attendanceRepository.findByDateBetween(LocalDate.now().minusDays(7), LocalDate.now());
        long recentPresent = recent.stream()
                .filter(a -> "PRESENT".equals(a.getStatus().name())).count();
        long recentTotal = recent.size();
        double attendanceTrend = recentTotal > 0 ? (recentPresent * 100.0) / recentTotal : 0;

        return "SCHOOL OVERVIEW:\n" +
               "  Total students: " + totalStudents + "\n" +
               "  Open contact messages: " + openContacts + "\n" +
               "  7-day attendance rate: " + String.format("%.1f%%", attendanceTrend) + "\n";
    }

    private String loadPrompt(String role) {
        try {
            Resource resource = "ADMIN".equalsIgnoreCase(role) ? adminPrompt : studentPrompt;
            return resource.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.warn("Failed to load prompt file: {}", e.getMessage());
            return "You are a helpful school assistant.";
        }
    }
}
