package com.ebank.ebankbot.web;

import com.ebank.ebankbot.agents.EBankAIAgent;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST du chatbot E-Bank (port 8083).
 *  - POST /api/chat  { "message": "...", "conversationId": "..." } -> { "answer": "..." }
 *  - GET  /api/chat?message=...&conversationId=...                 -> { "answer": "..." }
 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Tag(name = "Chat", description = "Chatbot IA E-Bank (Spring AI + outils MCP)")
public class ChatController {

    private static final String DEFAULT_CONVERSATION_ID = "rest-default";

    private final EBankAIAgent ebankAIAgent;

    @PostMapping
    @Operation(summary = "Poser une question a l'agent IA (corps JSON)")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        String conversationId = StringUtils.hasText(request.getConversationId())
                ? request.getConversationId() : DEFAULT_CONVERSATION_ID;
        String answer = ebankAIAgent.chat(request.getMessage(), conversationId);
        return ChatResponse.of(answer);
    }

    @GetMapping
    @Operation(summary = "Poser une question a l'agent IA (parametres de requete)")
    public ChatResponse chatGet(
            @RequestParam @Parameter(description = "Question en langage naturel") String message,
            @RequestParam(required = false) @Parameter(description = "Identifiant de conversation (optionnel)")
            String conversationId) {
        if (!StringUtils.hasText(message)) {
            throw new IllegalArgumentException("Le parametre 'message' est obligatoire");
        }
        String effectiveConversationId = StringUtils.hasText(conversationId)
                ? conversationId : DEFAULT_CONVERSATION_ID;
        String answer = ebankAIAgent.chat(message, effectiveConversationId);
        return ChatResponse.of(answer);
    }
}
