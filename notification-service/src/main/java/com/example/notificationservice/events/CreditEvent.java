package com.example.notificationservice.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CreditEvent(String eventId, String type, String reference,
                          String clientId, String status, String reason) {}