package com.example.creditservice.service;

import com.example.creditservice.entities.Channel;
import com.example.creditservice.entities.CreditRequest;
import com.example.creditservice.entities.CreditStatus;
import com.example.creditservice.repository.CreditRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CreditServiceTest {
    private final CreditRequestRepository repository = mock(CreditRequestRepository.class);
    private CreditService service;

    @BeforeEach
    void setUp() {
        service = new CreditService(repository, mock(ApplicationEventPublisher.class));
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void uneDemandeDeposeeEstEnAttenteAvecUneReference() {
        CreditRequest r = service.submit("c1", "imane", new BigDecimal("20000"), 24, Channel.ANGULAR);
        assertEquals(CreditStatus.EN_ATTENTE, r.getStatus());
        assertTrue(r.getReference().startsWith("CR-"));
    }

    @Test
    void unMontantHorsBornesEstRefuse() {
        assertThrows(CreditException.class,
                () -> service.submit("c1", "imane", new BigDecimal("10"), 24, Channel.TELEGRAM));
        verify(repository, never()).save(any());
    }

    @Test
    void uneDemandeTraiteeConserveSaDecision() {
        CreditRequest r = CreditRequest.builder().reference("CR-1")
                .channel(Channel.ANGULAR).status(CreditStatus.EN_ATTENTE).build();
        when(repository.findByReference("CR-1")).thenReturn(Optional.of(r));
        service.decide("CR-1", true, "Dossier solide", "conseiller");
        CreditException e = assertThrows(CreditException.class,
                () -> service.decide("CR-1", false, "Changement", "conseiller"));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertEquals(CreditStatus.ACCEPTEE, r.getStatus());
    }

    @Test
    void unClientNeVoitPasLaDemandeDUnAutre() {
        CreditRequest r = CreditRequest.builder().reference("CR-1").clientId("c1").build();
        when(repository.findByReference("CR-1")).thenReturn(Optional.of(r));
        CreditException e = assertThrows(CreditException.class,
                () -> service.findVisible("CR-1", "c2", false));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    }
}