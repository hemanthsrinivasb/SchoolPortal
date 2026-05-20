package com.example.example1.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CampusEventProducer {

    private final KafkaTemplate<String, CampusEvent> kafkaTemplate;

    @Value("${kafka.topics.campus-events:campus-events}")
    private String topic;

    public void sendEvent(String eventType, Long entityId, String actorEmail, String payload) {
        try {
            CampusEvent event = new CampusEvent(eventType, entityId, actorEmail, payload);
            kafkaTemplate.send(topic, eventType, event);
            log.debug("Kafka event sent: type={} entityId={}", eventType, entityId);
        } catch (Exception e) {
            // Kafka is optional; log and continue if not available
            log.warn("Kafka unavailable — event not sent: type={} error={}", eventType, e.getMessage());
        }
    }
}
