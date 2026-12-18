package com.ebank.ebankbot.agents;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.ObjectProvider;

import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires de l'agent IA avec ChatClient / ChatMemory / ToolCallbackProvider mockes
 * (aucun appel OpenAI ni MCP).
 */
class EBankAIAgentTest {

    @Test
    @SuppressWarnings("unchecked")
    void chatConfiguredAgentCallsChatClientAndReturnsContent() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient chatClient = mock(ChatClient.class);
        ChatClient.ChatClientRequestSpec requestSpec = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec callResponseSpec = mock(ChatClient.CallResponseSpec.class);
        ChatMemory chatMemory = mock(ChatMemory.class);
        ToolCallbackProvider mcpTools = mock(ToolCallbackProvider.class);

        ObjectProvider<ChatClient.Builder> builderProvider = mock(ObjectProvider.class);
        ObjectProvider<ToolCallbackProvider> toolsProvider = mock(ObjectProvider.class);

        when(builderProvider.getIfAvailable()).thenReturn(builder);
        when(toolsProvider.orderedStream()).thenReturn(Stream.of(mcpTools));
        when(builder.defaultSystem(anyString())).thenReturn(builder);
        when(builder.defaultAdvisors(any(Advisor[].class))).thenReturn(builder);
        when(builder.defaultToolCallbacks(any(ToolCallbackProvider[].class))).thenReturn(builder);
        when(builder.build()).thenReturn(chatClient);
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user("Bonjour")).thenReturn(requestSpec);
        when(requestSpec.advisors(any(Consumer.class))).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn("Bonjour, je suis l'assistant E-Bank.");

        EBankAIAgent agent = new EBankAIAgent(builderProvider, chatMemory, toolsProvider, "sk-test");

        assertThat(agent.isConfigured()).isTrue();
        String answer = agent.chat("Bonjour", "conv-1");
        assertThat(answer).isEqualTo("Bonjour, je suis l'assistant E-Bank.");
        verify(builder).defaultToolCallbacks(any(ToolCallbackProvider[].class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void agentWithoutApiKeyIsNotConfiguredAndThrowsClearException() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatMemory chatMemory = mock(ChatMemory.class);
        ObjectProvider<ChatClient.Builder> builderProvider = mock(ObjectProvider.class);
        ObjectProvider<ToolCallbackProvider> toolsProvider = mock(ObjectProvider.class);
        when(builderProvider.getIfAvailable()).thenReturn(builder);

        EBankAIAgent agent = new EBankAIAgent(builderProvider, chatMemory, toolsProvider, "");

        assertThat(agent.isConfigured()).isFalse();
        assertThatThrownBy(() -> agent.chat("Bonjour"))
                .isInstanceOf(OpenAiNotConfiguredException.class)
                .hasMessageContaining("OPENAI_API_KEY");
    }

    @Test
    @SuppressWarnings("unchecked")
    void agentWithoutChatClientBuilderIsNotConfigured() {
        ChatMemory chatMemory = mock(ChatMemory.class);
        ObjectProvider<ChatClient.Builder> builderProvider = mock(ObjectProvider.class);
        ObjectProvider<ToolCallbackProvider> toolsProvider = mock(ObjectProvider.class);
        when(builderProvider.getIfAvailable()).thenReturn(null);

        EBankAIAgent agent = new EBankAIAgent(builderProvider, chatMemory, toolsProvider, "sk-test");

        assertThat(agent.isConfigured()).isFalse();
        assertThatThrownBy(() -> agent.chat("Bonjour", "conv-1"))
                .isInstanceOf(OpenAiNotConfiguredException.class);
    }
}
