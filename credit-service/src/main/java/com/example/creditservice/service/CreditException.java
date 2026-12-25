package com.example.creditservice.service;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class CreditException extends RuntimeException {
    private final HttpStatus status;

    public CreditException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}