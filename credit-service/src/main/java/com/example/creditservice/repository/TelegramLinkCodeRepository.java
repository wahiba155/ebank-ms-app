package com.example.creditservice.repository;

import com.example.creditservice.entities.TelegramLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelegramLinkCodeRepository extends JpaRepository<TelegramLinkCode, String> {
    void deleteByClientId(String clientId);
}