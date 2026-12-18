package com.ebank.ebankbot.web;

import com.ebank.ebankbot.agents.EBankAIAgent;
import com.ebank.ebankbot.agents.OpenAiNotConfiguredException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test slice MVC du chatbot REST avec EBankAIAgent mocke
 * (aucun appel reseau OpenAI / MCP n'est effectue).
 */
@WebMvcTest(controllers = ChatController.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EBankAIAgent ebankAIAgent;

    @Test
    void postChatReturnsAnswer() throws Exception {
        when(ebankAIAgent.chat("Quels sont les clients ?", "rest-default"))
                .thenReturn("Voici les clients : John Doe, Jane Smith, Rachid Alaoui.");

        ChatRequest request = ChatRequest.builder().message("Quels sont les clients ?").build();

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Voici les clients : John Doe, Jane Smith, Rachid Alaoui."));
    }

    @Test
    void postChatUsesProvidedConversationId() throws Exception {
        when(ebankAIAgent.chat("Bonjour", "conv-42")).thenReturn("Bonjour !");

        ChatRequest request = ChatRequest.builder().message("Bonjour").conversationId("conv-42").build();

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Bonjour !"));

        verify(ebankAIAgent).chat("Bonjour", "conv-42");
    }

    @Test
    void postChatRejectsBlankMessage() throws Exception {
        ChatRequest request = ChatRequest.builder().message("   ").build();

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.message").exists());
    }

    @Test
    void getChatReturnsAnswer() throws Exception {
        when(ebankAIAgent.chat("Bonjour", "rest-default")).thenReturn("Bonjour, je suis l'assistant E-Bank.");

        mockMvc.perform(get("/api/chat").param("message", "Bonjour"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Bonjour, je suis l'assistant E-Bank."));
    }

    @Test
    void getChatUsesConversationIdParameter() throws Exception {
        when(ebankAIAgent.chat("Mes comptes", "conv-7")).thenReturn("Vous avez 2 comptes.");

        mockMvc.perform(get("/api/chat")
                        .param("message", "Mes comptes")
                        .param("conversationId", "conv-7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Vous avez 2 comptes."));
    }

    @Test
    void getChatWithoutMessageReturns400() throws Exception {
        mockMvc.perform(get("/api/chat"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void postChatReturns503WithClearMessageWhenOpenAiKeyIsMissing() throws Exception {
        when(ebankAIAgent.chat(anyString(), anyString())).thenThrow(new OpenAiNotConfiguredException(
                "La cle OpenAI n'est pas configuree. Definissez la variable d'environnement OPENAI_API_KEY."));

        ChatRequest request = ChatRequest.builder().message("Bonjour").build();

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("OPENAI_API_KEY")));
    }
}
