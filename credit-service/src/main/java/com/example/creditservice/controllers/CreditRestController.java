package com.example.creditservice.controllers;

import com.example.creditservice.controllers.CreditDtos.CreditView;
import com.example.creditservice.controllers.CreditDtos.Decision;
import com.example.creditservice.controllers.CreditDtos.NewCredit;
import com.example.creditservice.entities.Channel;
import com.example.creditservice.service.CreditException;
import com.example.creditservice.service.CreditService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import com.example.creditservice.controllers.CreditDtos.Dashboard;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class CreditRestController {
    private final CreditService creditService;

    @PostMapping("/credits")
    @ResponseStatus(HttpStatus.CREATED)
    public CreditView submit(@RequestBody NewCredit body, @AuthenticationPrincipal Jwt jwt) {
        return CreditView.of(creditService.submit(jwt.getSubject(),
                jwt.getClaimAsString("preferred_username"),
                body.amount(), body.durationMonths(), Channel.ANGULAR));
    }

    @GetMapping("/credits/mine")
    public List<CreditView> mine(@AuthenticationPrincipal Jwt jwt) {
        return creditService.findMine(jwt.getSubject()).stream().map(CreditView::of).toList();
    }

    @GetMapping("/credits/{reference}")
    public CreditView one(@PathVariable("reference") String reference, Authentication auth) {
        boolean conseiller = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CONSEILLER".equals(a.getAuthority()));
        return CreditView.of(creditService.findVisible(reference, auth.getName(), conseiller));
    }

    @PostMapping("/credits/{reference}/decision")
    public CreditView decide(@PathVariable("reference") String reference,
                             @RequestBody Decision body, @AuthenticationPrincipal Jwt jwt) {
        if (body.accepted() == null) {
            throw new CreditException(HttpStatus.BAD_REQUEST, "La décision est obligatoire.");
        }
        return CreditView.of(creditService.decide(reference, body.accepted(), body.reason(),
                jwt.getClaimAsString("preferred_username")));
    }
    @GetMapping("/credits")
    public List<CreditView> all(
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return creditService.findByPeriod(from, to).stream().map(CreditView::of).toList();
    }

    @GetMapping("/credits/dashboard")
    public Dashboard dashboard(
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return creditService.dashboard(from, to);
    }
}