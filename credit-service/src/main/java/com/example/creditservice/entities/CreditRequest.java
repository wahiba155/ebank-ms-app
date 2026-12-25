package com.example.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Empêche deux conseillers de traiter la même demande en même temps
    @Version
    private Long version;

    @Column(nullable = false, unique = true, updatable = false)
    private String reference;

    // "sub" du jeton Keycloak : l'identité vérifiée du client
    @Column(nullable = false, updatable = false)
    private String clientId;
    private String clientUsername;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
    private int durationMonths;

    @Enumerated(EnumType.STRING)
    private Channel channel;
    @Enumerated(EnumType.STRING)
    private CreditStatus status;

    private String decisionReason;
    private String decidedBy;
    private Instant createdAt;
    private Instant decidedAt;
}