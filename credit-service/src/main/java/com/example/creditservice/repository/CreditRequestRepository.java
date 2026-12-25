package com.example.creditservice.repository;

import com.example.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {
    Optional<CreditRequest> findByReference(String reference);

    List<CreditRequest> findByClientIdOrderByCreatedAtDesc(String clientId);

    List<CreditRequest> findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
            Instant from, Instant to);
}