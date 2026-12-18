package com.ebank.ebankservice.config;

import com.ebank.ebankservice.mcp.BankAccountMcpTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Enregistre les methodes @Tool de BankAccountMcpTools comme outils MCP.
 * Le serveur MCP (spring-ai-starter-mcp-server-webmvc) consomme automatiquement
 * les beans ToolCallbackProvider et les expose aux clients MCP.
 */
@Configuration
public class McpConfig {

    @Bean
    public ToolCallbackProvider bankAccountToolCallbackProvider(BankAccountMcpTools bankAccountMcpTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(bankAccountMcpTools)
                .build();
    }
}
