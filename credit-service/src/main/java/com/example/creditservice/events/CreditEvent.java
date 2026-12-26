package com.example.creditservice.events;

import com.example.creditservice.entities.CreditRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreditEvent(String eventId, String type, String reference, String clientId,
                          BigDecimal amount, int durationMonths, String channel,
                          String status, String reason, Instant occurredAt) {

    public static final String CREATED = "CREDIT_CREATED";
    public static final String DECIDED = "CREDIT_DECIDED";

    public static CreditEvent of(String type, CreditRequest r) {
        return new CreditEvent(UUID.randomUUID().toString(), type, r.getReference(), r.getClientId(),
                r.getAmount(), r.getDurationMonths(), r.getChannel().name(),
                r.getStatus().name(), r.getDecisionReason(), Instant.now());
    }
}