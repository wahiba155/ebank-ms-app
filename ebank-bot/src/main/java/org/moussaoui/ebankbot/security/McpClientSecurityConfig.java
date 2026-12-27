package org.moussaoui.ebankbot.security;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Ajoute le jeton du bot à chaque appel MCP
@Configuration
public class McpClientSecurityConfig {
    @Bean
    McpSyncHttpClientRequestCustomizer mcpBearerToken(ServiceTokenProvider tokens) {
        return (builder, method, endpoint, body, context) ->
                builder.setHeader("Authorization", "Bearer " + tokens.getToken());
    }
}