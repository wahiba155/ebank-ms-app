package com.example.creditservice.mcp;

import com.example.creditservice.entities.Channel;
import com.example.creditservice.entities.TelegramLink;
import com.example.creditservice.service.CreditService;
import com.example.creditservice.service.TelegramLinkService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CreditMcpTools {
    private final TelegramLinkService linkService;
    private final CreditService creditService;

    @McpTool(description = "Associate a Telegram chat with an E-Bank client using a one-time code")
    public String linkTelegramAccount(
            @McpToolParam(description = "Telegram chat id") String chatId,
            @McpToolParam(description = "One-time code") String code) {
        return linkService.link(chatId, code).getClientUsername();
    }

    @McpTool(description = "Return the E-Bank username linked to a Telegram chat")
    public String getLinkedClient(@McpToolParam(description = "Telegram chat id") String chatId) {
        return linkService.requireLink(chatId).getClientUsername();
    }

    @McpTool(description = "Submit a credit request already confirmed by the client, returns its reference")
    public String submitCreditRequest(
            @McpToolParam(description = "Telegram chat id") String chatId,
            @McpToolParam(description = "Amount in DH") String amount,
            @McpToolParam(description = "Duration in months") Integer durationMonths) {
        TelegramLink link = linkService.requireLink(chatId);
        return creditService.submit(link.getClientId(), link.getClientUsername(),
                new BigDecimal(amount), durationMonths, Channel.TELEGRAM).getReference();
    }

    @McpTool(description = "List the latest credit requests of the client linked to a Telegram chat")
    public String getMyCreditRequests(@McpToolParam(description = "Telegram chat id") String chatId) {
        TelegramLink link = linkService.requireLink(chatId);
        String list = creditService.findMine(link.getClientId()).stream()
                .limit(10)
                .map(r -> r.getReference() + "\n   " + r.getAmount().toBigInteger() + " DH sur "
                        + r.getDurationMonths() + " mois\n   Statut : " + switch (r.getStatus()) {
                    case EN_ATTENTE -> "en attente";
                    case ACCEPTEE -> "acceptée";
                    case REFUSEE -> "refusée";
                }
                        + (r.getDecisionReason() == null ? "" : "\n   Motif : " + r.getDecisionReason()))
                .collect(Collectors.joining("\n\n"));
        return list.isEmpty() ? "Vous n'avez aucune demande." : list;
    }
}