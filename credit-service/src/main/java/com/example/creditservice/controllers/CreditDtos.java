package com.example.creditservice.controllers;

import com.example.creditservice.entities.Channel;
import com.example.creditservice.entities.CreditRequest;
import com.example.creditservice.entities.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;

public final class CreditDtos {
    private CreditDtos() {}

    // Aucun clientId ici : l'identité vient toujours du jeton
    public record NewCredit(BigDecimal amount, Integer durationMonths) {}

    public record Decision(Boolean accepted, String reason) {}

    public record CreditView(String reference, String clientUsername, BigDecimal amount,
                             int durationMonths, Channel channel, CreditStatus status,
                             String decisionReason, Instant createdAt, Instant decidedAt) {
        public static CreditView of(CreditRequest r) {
            return new CreditView(r.getReference(), r.getClientUsername(), r.getAmount(),
                    r.getDurationMonths(), r.getChannel(), r.getStatus(),
                    r.getDecisionReason(), r.getCreatedAt(), r.getDecidedAt());
        }
    }
}