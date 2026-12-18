package com.ebank.customerservice.config;

import com.ebank.customerservice.mcp.CustomerMcpTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Enregistre les methodes @Tool de CustomerMcpTools comme outils MCP.
 * Le serveur MCP (spring-ai-starter-mcp-server-webmvc) consomme automatiquement
 * les beans ToolCallbackProvider et les expose aux clients MCP.
 */
@Configuration
public class McpConfig {

    @Bean
    public ToolCallbackProvider customerToolCallbackProvider(CustomerMcpTools customerMcpTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(customerMcpTools)
                .build();
    }
}
