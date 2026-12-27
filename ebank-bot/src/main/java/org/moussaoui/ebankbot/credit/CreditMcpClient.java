package org.moussaoui.ebankbot.credit;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.moussaoui.ebankbot.security.ServiceTokenProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;

@Component
public class CreditMcpClient {
    // Refus métier : le message est destiné au client
    public static class RefusedException extends RuntimeException {
        public RefusedException(String message) {
            super(message);
        }
    }

    private final ServiceTokenProvider tokens;
    private final String url;

    public CreditMcpClient(ServiceTokenProvider tokens, @Value("${credit.mcp.url}") String url) {
        this.tokens = tokens;
        this.url = url;
    }

    public String call(String tool, Map<String, Object> arguments) {
        HttpClientStreamableHttpTransport transport = HttpClientStreamableHttpTransport.builder(url)
                .endpoint("/mcp")
                .httpRequestCustomizer((builder, method, endpoint, body, context) ->
                        builder.setHeader("Authorization", "Bearer " + tokens.getToken()))
                .build();
        try (McpSyncClient client = McpClient.sync(transport)
                .requestTimeout(Duration.ofSeconds(10)).build()) {
            client.initialize();
            McpSchema.CallToolResult result = client.callTool(
                    McpSchema.CallToolRequest.builder(tool).arguments(arguments).build());
            String text = result.content().stream()
                    .filter(McpSchema.TextContent.class::isInstance)
                    .map(c -> ((McpSchema.TextContent) c).text())
                    .findFirst().orElse("");
            if (Boolean.TRUE.equals(result.isError())) {
                // Spring AI place le message d'origine sur la dernière ligne
                String[] lines = text.strip().split("\\R");
                throw new RefusedException(lines[lines.length - 1]);
            }
            return text;
        }
    }
}