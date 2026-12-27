package com.example.creditservice.controllers;

import com.example.creditservice.entities.TelegramLinkCode;
import com.example.creditservice.service.TelegramLinkService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequiredArgsConstructor
public class TelegramRestController {
    private final TelegramLinkService linkService;

    public record LinkCode(String code, Instant expiresAt) {}

    public record LinkStatus(boolean linked) {}

    @PostMapping("/telegram/link-code")
    public LinkCode createCode(@AuthenticationPrincipal Jwt jwt) {
        TelegramLinkCode code = linkService.createCode(jwt.getSubject(),
                jwt.getClaimAsString("preferred_username"));
        return new LinkCode(code.getCode(), code.getExpiresAt());
    }

    @GetMapping("/telegram/link")
    public LinkStatus status(@AuthenticationPrincipal Jwt jwt) {
        return new LinkStatus(linkService.isLinked(jwt.getSubject()));
    }
}