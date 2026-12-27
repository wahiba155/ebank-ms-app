package com.example.creditservice.service;

import com.example.creditservice.entities.TelegramLink;
import com.example.creditservice.entities.TelegramLinkCode;
import com.example.creditservice.repository.TelegramLinkCodeRepository;
import com.example.creditservice.repository.TelegramLinkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class TelegramLinkService {
    // Sans I, O, 0 et 1, trop faciles à confondre
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Duration VALIDITY = Duration.ofMinutes(10);

    private final TelegramLinkRepository links;
    private final TelegramLinkCodeRepository codes;
    private final SecureRandom random = new SecureRandom();

    @Transactional
    public TelegramLinkCode createCode(String clientId, String username) {
        codes.deleteByClientId(clientId);
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return codes.save(new TelegramLinkCode(code.toString(), clientId, username,
                Instant.now().plus(VALIDITY)));
    }

    @Transactional
    public TelegramLink link(String chatId, String code) {
        TelegramLinkCode found = codes.findById(code.trim().toUpperCase())
                .filter(c -> c.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> new CreditException(HttpStatus.BAD_REQUEST,
                        "Code invalide ou expiré. Générez-en un nouveau dans E-Bank."));
        codes.delete(found);
        // Un client n'a qu'un seul compte Telegram associé : l'ancien est remplacé
        links.findByClientId(found.getClientId())
                .filter(old -> !old.getChatId().equals(chatId))
                .ifPresent(old -> {
                    links.delete(old);
                    links.flush();
                });
        return links.save(new TelegramLink(chatId, found.getClientId(), found.getClientUsername()));
    }

    public TelegramLink requireLink(String chatId) {
        return links.findById(chatId).orElseThrow(() -> new CreditException(HttpStatus.FORBIDDEN,
                "Compte Telegram non associé. Ouvrez la page Telegram dans E-Bank, puis envoyez /lier CODE."));
    }

    public boolean isLinked(String clientId) {
        return links.findByClientId(clientId).isPresent();
    }
}