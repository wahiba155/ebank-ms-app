package com.example.notificationservice.events;

import com.example.notificationservice.entities.Notification;
import com.example.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class CreditEventListener {
    private final NotificationRepository repository;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "credit-events")
    public void onEvent(String json) {
        CreditEvent event = objectMapper.readValue(json, CreditEvent.class);
        if (!"CREDIT_DECIDED".equals(event.type())) {
            return;
        }
        if (repository.existsByEventId(event.eventId())) {
            log.info("Événement {} déjà traité, ignoré", event.eventId());
            return;
        }
        String decision = "ACCEPTEE".equals(event.status()) ? "acceptée" : "refusée";
        repository.save(Notification.builder()
                .eventId(event.eventId())
                .clientId(event.clientId())
                .reference(event.reference())
                .message("Votre demande " + event.reference() + " a été " + decision
                        + ". Motif : " + event.reason())
                .createdAt(Instant.now())
                .build());
        log.info("Notification créée pour l'événement {}", event.eventId());
    }
}