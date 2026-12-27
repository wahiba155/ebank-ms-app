package com.example.notificationservice.repository;

import com.example.notificationservice.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByEventId(String eventId);

    List<Notification> findByClientIdOrderByCreatedAtDesc(String clientId);

    Optional<Notification> findByIdAndClientId(Long id, String clientId);
}