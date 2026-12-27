package com.example.creditservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class TelegramLink {
    @Id
    private String chatId;
    @Column(nullable = false, unique = true)
    private String clientId;
    private String clientUsername;
}