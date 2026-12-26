package com.example.creditservice.events;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class CreditEventPublisher {
    public static final String TOPIC = "credit-events";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    // AFTER_COMMIT : rien ne part dans Kafka si l'enregistrement en base échoue
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(CreditEvent event) {
        try {
            kafkaTemplate.send(TOPIC, event.reference(), objectMapper.writeValueAsString(event))
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            log.error("Événement {} non publié", event.eventId(), error);
                        }
                    });
        } catch (Exception e) {
            log.error("Événement {} non publié", event.eventId(), e);
        }
    }

    @Configuration
    static class TopicConfig {
        @Bean
        NewTopic creditEvents() {
            return TopicBuilder.name(TOPIC).partitions(3).replicas(1).build();
        }
    }
}