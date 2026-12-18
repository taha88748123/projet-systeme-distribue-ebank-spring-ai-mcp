package com.ebank.ebankbot.agents;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * Agent IA E-Bank base sur Spring AI (ChatClient + modele OpenAI).
 *
 * - Le ChatClient.Builder est auto-configure par spring-ai-starter-model-openai ;
 * - Les outils MCP (customer-service + ebank-service) sont fournis par le
 *   ToolCallbackProvider auto-configure par spring-ai-starter-mcp-client ;
 * - Une memoire de conversation (MessageChatMemoryAdvisor + ChatMemory) permet
 *   de conserver le contexte par conversationId ;
 * - Si la cle OpenAI est absente, l'agent reste instanciable mais chaque question
 *   leve OpenAiNotConfiguredException (message clair cote API REST).
 */
@Service
public class EBankAIAgent {

    private static final Logger log = LoggerFactory.getLogger(EBankAIAgent.class);

    public static final String SYSTEM_PROMPT = """
            Tu es l'assistant bancaire intelligent de la banque E-Bank.
            Tu reponds toujours en francais, de maniere claire, concise et courtoise.
            Tu disposes d'outils MCP pour consulter et gerer les clients (customer-service)
            et les comptes bancaires (ebank-service) : listCustomers, getCustomerById,
            searchCustomers, createCustomer, listAccounts, getAccountById,
            getAccountsByCustomer, createAccount, deleteAccount.
            Utilise systematiquement ces outils pour repondre a toute question portant sur
            des clients, des comptes, des soldes ou des operations bancaires : n'invente jamais
            de donnees. Avant de creer un compte, verifie que le client existe (getCustomerById).
            Avant de supprimer un client ou un compte, demande confirmation a l'utilisateur.
            Si une information n'est pas disponible via les outils, dis-le clairement.
            """;

    /** Null si la cle OpenAI n'est pas configuree (voir OpenAiKeyEnvironmentPostProcessor). */
    private final ChatClient chatClient;

    public EBankAIAgent(ObjectProvider<ChatClient.Builder> chatClientBuilderProvider,
                        ChatMemory chatMemory,
                        ObjectProvider<ToolCallbackProvider> toolCallbackProviders,
                        @Value("${spring.ai.openai.api-key:}") String openAiApiKey) {
        ChatClient.Builder builder = chatClientBuilderProvider.getIfAvailable();
        if (builder == null || !StringUtils.hasText(openAiApiKey)) {
            this.chatClient = null;
            log.warn("Cle OpenAI absente (variable d'environnement OPENAI_API_KEY) : "
                    + "l'agent IA est demarre mais /api/chat renverra une erreur 503 tant qu'elle n'est pas definie.");
            return;
        }

        ChatClient.Builder configuredBuilder = builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build());

        List<ToolCallbackProvider> providers = toolCallbackProviders.orderedStream().toList();
        if (!providers.isEmpty()) {
            configuredBuilder.defaultToolCallbacks(providers.toArray(ToolCallbackProvider[]::new));
            log.info("Agent IA E-Bank initialise avec {} fournisseur(s) d'outils MCP.", providers.size());
        } else {
            log.warn("Aucun outil MCP disponible : verifiez que customer-service et ebank-service sont demarres.");
        }
        this.chatClient = configuredBuilder.build();
    }

    public boolean isConfigured() {
        return chatClient != null;
    }

    /**
     * Question simple (conversation par defaut).
     */
    public String chat(String message) {
        return chat(message, ChatMemory.DEFAULT_CONVERSATION_ID);
    }

    /**
     * Pose une question a l'agent IA dans une conversation donnee.
     * L'agent peut appeler les outils MCP des microservices pour repondre.
     *
     * @throws OpenAiNotConfiguredException si la cle OpenAI n'est pas configuree
     */
    public String chat(String message, String conversationId) {
        if (chatClient == null) {
            throw new OpenAiNotConfiguredException(
                    "La cle OpenAI n'est pas configuree. Definissez la variable d'environnement "
                            + "OPENAI_API_KEY (PowerShell : $env:OPENAI_API_KEY=\"sk-...\") "
                            + "puis redemarrez ebank-bot.");
        }
        String effectiveConversationId = StringUtils.hasText(conversationId)
                ? conversationId : ChatMemory.DEFAULT_CONVERSATION_ID;
        return chatClient.prompt()
                .user(message)
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, effectiveConversationId))
                .call()
                .content();
    }
}
