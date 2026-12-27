package com.example.notificationservice.events;

import com.example.notificationservice.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CreditEventListenerTest {
    private static final String DECIDED = """
            {"eventId":"e1","type":"CREDIT_DECIDED","reference":"CR-1",
             "clientId":"c1","status":"ACCEPTEE","reason":"ok"}""";

    private final NotificationRepository repository = mock(NotificationRepository.class);
    private final CreditEventListener listener =
            new CreditEventListener(repository, JsonMapper.builder().build());

    @Test
    void unMemeEvenementRecuDeuxFoisNeCreeQuUneNotification() {
        when(repository.existsByEventId("e1")).thenReturn(false, true);
        listener.onEvent(DECIDED);
        listener.onEvent(DECIDED);
        verify(repository, times(1)).save(any());
    }

    @Test
    void unEvenementDeCreationNeNotifiePasLeClient() {
        listener.onEvent(DECIDED.replace("CREDIT_DECIDED", "CREDIT_CREATED"));
        verify(repository, never()).save(any());
    }
}