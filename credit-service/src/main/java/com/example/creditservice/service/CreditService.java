package com.example.creditservice.service;

import com.example.creditservice.controllers.CreditDtos.Dashboard;
import com.example.creditservice.entities.Channel;
import com.example.creditservice.entities.CreditRequest;
import com.example.creditservice.entities.CreditStatus;
import com.example.creditservice.events.CreditEvent;
import com.example.creditservice.repository.CreditRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CreditService {
    private static final BigDecimal MIN_AMOUNT = new BigDecimal("1000");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("500000");
    private static final int MIN_DURATION = 6;
    private static final int MAX_DURATION = 84;

    private final CreditRequestRepository repository;
    private final ApplicationEventPublisher events;

    @Transactional
    public CreditRequest submit(String clientId, String username,
                                BigDecimal amount, Integer durationMonths, Channel channel) {
        if (amount == null || amount.compareTo(MIN_AMOUNT) < 0 || amount.compareTo(MAX_AMOUNT) > 0) {
            throw new CreditException(HttpStatus.BAD_REQUEST,
                    "Le montant doit être compris entre 1000 et 500000 DH.");
        }
        if (durationMonths == null || durationMonths < MIN_DURATION || durationMonths > MAX_DURATION) {
            throw new CreditException(HttpStatus.BAD_REQUEST,
                    "La durée doit être comprise entre 6 et 84 mois.");
        }
        CreditRequest request = CreditRequest.builder()
                .reference(newReference())
                .clientId(clientId)
                .clientUsername(username)
                .amount(amount)
                .durationMonths(durationMonths)
                .channel(channel)
                .status(CreditStatus.EN_ATTENTE)
                .createdAt(Instant.now())
                .build();
        CreditRequest saved = repository.save(request);
        events.publishEvent(CreditEvent.of(CreditEvent.CREATED, saved));
        return saved;
    }

    @Transactional
    public CreditRequest decide(String reference, boolean accepted, String reason, String conseiller) {
        if (reason == null || reason.isBlank()) {
            throw new CreditException(HttpStatus.BAD_REQUEST, "Le motif est obligatoire.");
        }
        CreditRequest request = find(reference);
        if (request.getStatus() != CreditStatus.EN_ATTENTE) {
            throw new CreditException(HttpStatus.CONFLICT, "Cette demande a déjà été traitée.");
        }
        request.setStatus(accepted ? CreditStatus.ACCEPTEE : CreditStatus.REFUSEE);
        request.setDecisionReason(reason.trim());
        request.setDecidedBy(conseiller);
        request.setDecidedAt(Instant.now());
        CreditRequest saved = repository.save(request);
        events.publishEvent(CreditEvent.of(CreditEvent.DECIDED, saved));
        return saved;
    }

    public List<CreditRequest> findMine(String clientId) {
        return repository.findByClientIdOrderByCreatedAtDesc(clientId);
    }

    public CreditRequest findVisible(String reference, String userId, boolean conseiller) {
        CreditRequest request = find(reference);
        if (!conseiller && !request.getClientId().equals(userId)) {
            throw new CreditException(HttpStatus.FORBIDDEN, "Cette demande ne vous appartient pas.");
        }
        return request;
    }

    // Le filtre porte sur la date de dépôt ; le jour "to" est inclus
    public List<CreditRequest> findByPeriod(LocalDate from, LocalDate to) {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate start = from != null ? from : LocalDate.of(2000, 1, 1);
        LocalDate end = to != null ? to : LocalDate.now();
        return repository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
                start.atStartOfDay(zone).toInstant(),
                end.plusDays(1).atStartOfDay(zone).toInstant());
    }

    public Dashboard dashboard(LocalDate from, LocalDate to) {
        List<CreditRequest> requests = findByPeriod(from, to);
        var average = requests.stream()
                .filter(r -> r.getDecidedAt() != null)
                .mapToLong(r -> Duration.between(r.getCreatedAt(), r.getDecidedAt()).toSeconds())
                .average();
        return new Dashboard(
                count(requests, CreditStatus.EN_ATTENTE),
                count(requests, CreditStatus.ACCEPTEE),
                count(requests, CreditStatus.REFUSEE),
                average.isPresent() ? average.getAsDouble() : null);
    }

    private long count(List<CreditRequest> requests, CreditStatus status) {
        return requests.stream().filter(r -> r.getStatus() == status).count();
    }

    private CreditRequest find(String reference) {
        return repository.findByReference(reference).orElseThrow(() ->
                new CreditException(HttpStatus.NOT_FOUND, "Demande introuvable."));
    }

    private String newReference() {
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return "CR-" + Year.now() + "-" + suffix;
    }
}