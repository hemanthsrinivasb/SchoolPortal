package com.example.example1.service;

import com.example.example1.model.Notification;
import com.example.example1.model.Person;
import com.example.example1.repository.NotificationRepository;
import com.example.example1.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final PersonRepository personRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public Notification createNotification(Integer recipientId, String title, String message,
                                           Notification.NotificationType type) {
        Person recipient = personRepository.findById(recipientId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + recipientId));
        Notification n = new Notification();
        n.setRecipient(recipient);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        n.setRead(false);
        Notification saved = notificationRepository.save(n);

        // Push to connected WebSocket client
        try {
            messagingTemplate.convertAndSendToUser(
                    recipient.getEmail(),
                    "/queue/notifications",
                    Map.of("id", saved.getId(), "title", title, "message", message, "type", type.name())
            );
        } catch (Exception e) {
            log.debug("WebSocket push skipped (user not connected): {}", recipient.getEmail());
        }

        return saved;
    }

    public List<Notification> getUnread(Integer recipientId) {
        Person recipient = personRepository.findById(recipientId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + recipientId));
        return notificationRepository.findByRecipientAndReadFalseOrderBySentAtDesc(recipient);
    }

    public List<Notification> getAll(Integer recipientId) {
        Person recipient = personRepository.findById(recipientId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + recipientId));
        return notificationRepository.findByRecipientOrderBySentAtDesc(recipient);
    }

    public long getUnreadCount(Integer recipientId) {
        Person recipient = personRepository.findById(recipientId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + recipientId));
        return notificationRepository.countByRecipientAndReadFalse(recipient);
    }

    public Notification markAsRead(Long notificationId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));
        n.setRead(true);
        return notificationRepository.save(n);
    }

    public void broadcastToRole(String roleName, String title, String message,
                                Notification.NotificationType type) {
        personRepository.findAll().stream()
                .filter(p -> roleName.equalsIgnoreCase(p.getRoles().getRoleName()))
                .forEach(p -> {
                    try {
                        createNotification(p.getPersonId(), title, message, type);
                    } catch (Exception e) {
                        log.warn("Failed to notify personId={}: {}", p.getPersonId(), e.getMessage());
                    }
                });
    }
}
