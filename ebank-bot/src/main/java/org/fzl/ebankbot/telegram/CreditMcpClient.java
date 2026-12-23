package org.fzl.ebankbot.telegram;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.http.HttpRequest;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class CreditMcpClient {
    private final String url;
    private final String token;

    public CreditMcpClient(@Value("${app.credit-service.url}") String url,
                           @Value("${app.internal.token}") String token) {
        this.url = url;
        this.token = token;
    }

    public String call(String tool, Map<String, Object> arguments) {
        var transport = HttpClientStreamableHttpTransport.builder(url)
                .requestBuilder(HttpRequest.newBuilder().header("X-Internal-Token", token))
                .build();
        try (McpSyncClient client = McpClient.sync(transport).build()) {
            client.initialize();
            var result = client.callTool(new McpSchema.CallToolRequest(tool, arguments));
            if (Boolean.TRUE.equals(result.isError())) {
                throw new IllegalStateException("MCP tool failed: " + tool);
            }
            return result.content().stream()
                    .filter(McpSchema.TextContent.class::isInstance)
                    .map(c -> ((McpSchema.TextContent) c).text())
                    .collect(Collectors.joining("\n"));
        }
    }
}
