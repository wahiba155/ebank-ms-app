package com.example.notificationservice.controllers;

import com.example.notificationservice.entities.Notification;
import com.example.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class NotificationRestController {
    private final NotificationRepository repository;

    public record NotificationView(Long id, String reference, String message,
                                   Instant createdAt, boolean seen) {}

    @GetMapping("/notifications")
    public List<NotificationView> mine(@AuthenticationPrincipal Jwt jwt) {
        return repository.findByClientIdOrderByCreatedAtDesc(jwt.getSubject()).stream()
                .map(n -> new NotificationView(n.getId(), n.getReference(), n.getMessage(),
                        n.getCreatedAt(), n.isSeen()))
                .toList();
    }

    @PostMapping("/notifications/{id}/seen")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markSeen(@PathVariable("id") Long id, @AuthenticationPrincipal Jwt jwt) {
        Notification notification = repository.findByIdAndClientId(id, jwt.getSubject())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        notification.setSeen(true);
        repository.save(notification);
    }
}