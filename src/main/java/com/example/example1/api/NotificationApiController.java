package com.example.example1.api;

import com.example.example1.model.Notification;
import com.example.example1.model.Person;
import com.example.example1.repository.PersonRepository;
import com.example.example1.service.NotificationService;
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
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "User notification inbox and broadcast")
@SecurityRequirement(name = "bearerAuth")
public class NotificationApiController {

    private final NotificationService notificationService;
    private final PersonRepository personRepository;

    @GetMapping
    @Operation(summary = "Get all notifications for the current user")
    public ResponseEntity<List<Notification>> getAll(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(notificationService.getAll(resolvePersonId(userDetails)));
    }

    @GetMapping("/unread")
    @Operation(summary = "Get unread notifications for the current user")
    public ResponseEntity<List<Notification>> getUnread(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(notificationService.getUnread(resolvePersonId(userDetails)));
    }

    @GetMapping("/unread/count")
    @Operation(summary = "Get unread notification count for the current user")
    public ResponseEntity<Map<String, Long>> getUnreadCount(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(Map.of("count", notificationService.getUnreadCount(resolvePersonId(userDetails))));
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ResponseEntity<Notification> markAsRead(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.markAsRead(id));
    }

    @PostMapping("/broadcast")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Broadcast a notification to all users with a given role (Admin only)")
    public ResponseEntity<Void> broadcast(@RequestBody Map<String, String> body) {
        String role    = body.getOrDefault("role", "STUDENT");
        String title   = body.get("title");
        String message = body.get("message");
        Notification.NotificationType type = Notification.NotificationType.valueOf(
                body.getOrDefault("type", "INFO").toUpperCase());
        notificationService.broadcastToRole(role, title, message, type);
        return ResponseEntity.noContent().build();
    }

    private Integer resolvePersonId(UserDetails userDetails) {
        Person person = personRepository.readByEmail(userDetails.getUsername());
        if (person == null) {
            throw new IllegalArgumentException("User not found: " + userDetails.getUsername());
        }
        return person.getPersonId();
    }
}
