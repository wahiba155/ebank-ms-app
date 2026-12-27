package org.moussaoui.ebankbot.Agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class EbankAiAgent {
    private final ChatClient conseillerClient;
    private final ChatClient publicClient;

    public EbankAiAgent(ChatClient.Builder builder, ChatMemory chatMemory, ToolCallbackProvider tools) {
        MessageChatMemoryAdvisor memory = MessageChatMemoryAdvisor.builder(chatMemory).build();
        // Telegram et Discord : aucun outil, donc aucun accès aux données
        this.publicClient = builder.clone()
                .defaultSystem("""
                        Vous êtes l'assistant public d'E-Bank. Vous n'avez accès à aucune donnée client.
                        Pour un crédit, invitez l'utilisateur à envoyer /credit.
                        N'annoncez jamais qu'une demande a été enregistrée.
                        """)
                .defaultAdvisors(memory)
                .build();
        // Interface web du conseiller : accès aux clients et aux comptes via MCP
        this.conseillerClient = builder.clone()
                .defaultSystem("""
                        Vous êtes un assistant qui répond aux questions sur les clients et les comptes
                        bancaires, en fonction du contexte fourni.
                        Si aucun contexte n'est fourni, répondez JE NE SAIS PAS.
                        """)
                .defaultAdvisors(memory)
                .defaultTools((Object[]) tools.getToolCallbacks())
                .build();
    }

    public String chat(Prompt prompt, String conversationId) {
        return conseillerClient.prompt(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call().content();
    }

    public Flux<String> chatStream(Prompt prompt, String conversationId) {
        return conseillerClient.prompt(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream().content();
    }

    public String chatPublic(Prompt prompt, String conversationId) {
        return publicClient.prompt(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call().content();
    }
}