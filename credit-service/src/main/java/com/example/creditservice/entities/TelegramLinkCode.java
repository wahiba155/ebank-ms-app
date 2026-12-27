package com.example.creditservice.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;

import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class TelegramLinkCode {
    @Id
    private String code;
    private String clientId;
    private String clientUsername;
    private Instant expiresAt;
}