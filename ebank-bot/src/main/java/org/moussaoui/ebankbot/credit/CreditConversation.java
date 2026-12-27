package org.moussaoui.ebankbot.credit;

import org.moussaoui.ebankbot.credit.CreditMcpClient.RefusedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

// Dialogue programmé : rien n'est envoyé au credit-service avant le OUI du client
@Component
public class CreditConversation {
    private static final Logger log = LoggerFactory.getLogger(CreditConversation.class);
    private static final String HELP = """
            Bienvenue sur E-Bank.
            /lier CODE : associer votre compte
            /credit : demander un crédit
            /suivi : consulter vos demandes
            /annuler : abandonner la demande en cours""";

    private enum Step { AMOUNT, DURATION, CONFIRM }

    private static final class Draft {
        private Step step = Step.AMOUNT;
        private BigDecimal amount;
        private int duration;
    }

    private final Map<Long, Draft> drafts = new ConcurrentHashMap<>();
    private final CreditMcpClient mcp;

    public CreditConversation(CreditMcpClient mcp) {
        this.mcp = mcp;
    }

    // Vide si le message ne concerne pas le crédit : l'assistant IA prend le relais
    public Optional<String> handle(long chatId, String message) {
        String text = message.trim();
        String chat = String.valueOf(chatId);
        String[] words = text.split("\\s+");
        switch (words[0].toLowerCase()) {
            case "/start", "/aide" -> {
                return Optional.of(HELP);
            }
            case "/lier" -> {
                if (words.length != 2) {
                    return Optional.of("Envoyez /lier suivi du code affiché dans E-Bank.");
                }
                return Optional.of(safely(() -> "Compte associé à "
                        + mcp.call("linkTelegramAccount", Map.of("chatId", chat, "code", words[1])) + "."));
            }
            case "/credit" -> {
                return Optional.of(safely(() -> {
                    String username = mcp.call("getLinkedClient", Map.of("chatId", chat));
                    drafts.put(chatId, new Draft());
                    return "Bonjour " + username + ". Quel montant souhaitez-vous, en DH ? (1000 à 500000)";
                }));
            }
            case "/suivi" -> {
                return Optional.of(safely(() ->
                        mcp.call("getMyCreditRequests", Map.of("chatId", chat))));
            }
            case "/annuler" -> {
                return Optional.of(drafts.remove(chatId) != null
                        ? "Demande abandonnée. Rien n'a été enregistré." : "Aucune demande en cours.");
            }
            default -> {
                Draft draft = drafts.get(chatId);
                return draft == null ? Optional.empty() : Optional.of(next(chatId, draft, text));
            }
        }
    }

    private String next(long chatId, Draft draft, String text) {
        switch (draft.step) {
            case AMOUNT -> {
                try {
                    draft.amount = new BigDecimal(text.replaceAll("\\s", "").replace(',', '.'));
                } catch (NumberFormatException e) {
                    return "Je n'ai pas compris. Envoyez seulement un nombre, par exemple 20000.";
                }
                draft.step = Step.DURATION;
                return "Sur combien de mois ? (6 à 84)";
            }
            case DURATION -> {
                try {
                    draft.duration = Integer.parseInt(text);
                } catch (NumberFormatException e) {
                    return "Envoyez un nombre entier de mois, par exemple 24.";
                }
                draft.step = Step.CONFIRM;
                return "Récapitulatif : crédit de " + draft.amount.toPlainString() + " DH sur "
                        + draft.duration + " mois.\nRépondez OUI pour confirmer ou NON pour abandonner.";
            }
            default -> {
                if ("non".equalsIgnoreCase(text)) {
                    drafts.remove(chatId);
                    return "Demande abandonnée. Rien n'a été enregistré.";
                }
                if (!"oui".equalsIgnoreCase(text)) {
                    return "Répondez OUI pour confirmer ou NON pour abandonner.";
                }
                drafts.remove(chatId);
                return safely(() -> "Demande enregistrée. Référence : "
                        + mcp.call("submitCreditRequest", Map.of(
                        "chatId", String.valueOf(chatId),
                        "amount", draft.amount.toPlainString(),
                        "durationMonths", draft.duration)));
            }
        }
    }

    private String safely(Supplier<String> action) {
        try {
            return action.get();
        } catch (RefusedException e) {
            return e.getMessage();
        } catch (Exception e) {
            log.error("Appel MCP en échec", e);
            return "Le service de crédit est indisponible. Vérifiez vos demandes dans E-Bank avant de réessayer.";
        }
    }
}