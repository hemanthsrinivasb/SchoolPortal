package com.example.example1.event;

import java.time.LocalDateTime;

public record CampusEvent(
        String eventType,
        Long entityId,
        String actorEmail,
        String payload,
        LocalDateTime timestamp
) {
    public CampusEvent(String eventType, Long entityId, String actorEmail, String payload) {
        this(eventType, entityId, actorEmail, payload, LocalDateTime.now());
    }
}
