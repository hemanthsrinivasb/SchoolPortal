package com.example.example1.event;

import com.example.example1.model.Notification;
import com.example.example1.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Component
@RequiredArgsConstructor
public class CampusEventConsumer {

    private final NotificationService notificationService;

    // ── In-memory daily counters ─────────────────────────────────────────────
    private final ConcurrentHashMap<String, AtomicLong> counters = new ConcurrentHashMap<>();

    @KafkaListener(topics = "${kafka.topics.campus-events:campus-events}", groupId = "campus-consumer-group")
    public void consume(CampusEvent event) {
        log.info("Kafka event received: type={} entityId={}", event.eventType(), event.entityId());

        // Increment counter for this event type
        counters.computeIfAbsent(event.eventType(), k -> new AtomicLong(0)).incrementAndGet();

        switch (event.eventType()) {
            case "ATTENDANCE_MARKED" -> handleAttendanceMarked(event);
            case "GRADE_UPDATED"     -> log.info("Grade updated for entity={}", event.entityId());
            case "ASSIGNMENT_SUBMITTED" -> handleAssignmentSubmitted(event);
            default -> log.debug("Unhandled event type: {}", event.eventType());
        }
    }

    public java.util.Map<String, Long> getEventStats() {
        java.util.Map<String, Long> stats = new java.util.LinkedHashMap<>();
        counters.forEach((k, v) -> stats.put(k, v.get()));
        return stats;
    }

    public void resetCounters() {
        counters.forEach((k, v) -> v.set(0));
    }

    // ── Event handlers ────────────────────────────────────────────────────────

    private void handleAttendanceMarked(CampusEvent event) {
        log.debug("Attendance marked: student={} by={}", event.entityId(), event.actorEmail());
    }

    private void handleAssignmentSubmitted(CampusEvent event) {
        try {
            // Notify all admins that an assignment was submitted
            notificationService.broadcastToRole("ADMIN",
                    "Assignment Submitted",
                    "Student submitted assignment: " + event.payload(),
                    Notification.NotificationType.INFO);
        } catch (Exception e) {
            log.warn("Could not notify on assignment submission: {}", e.getMessage());
        }
    }
}
