package com.ebank.ebankbot.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * Spring AI 1.0.0 exige une cle OpenAI non vide pour creer le bean OpenAiChatModel
 * (OpenAIAutoConfigurationUtil.resolveConnectionProperties utilise Assert.hasText sur apiKey).
 *
 * Afin que ebank-bot puisse demarrer meme sans cle OpenAI et renvoyer un message d'erreur
 * clair sur /api/chat (HTTP 503), on desactive les autoconfigurations du modele de chat
 * et du ChatClient.Builder lorsque la cle est absente. EBankAIAgent detecte alors l'absence
 * de ChatClient.Builder et leve OpenAiNotConfiguredException.
 */
public class OpenAiKeyEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String apiKey = environment.getProperty("spring.ai.openai.api-key");
        if (!StringUtils.hasText(apiKey)) {
            Map<String, Object> overrides = new HashMap<>();
            overrides.put("spring.ai.model.chat", "none");
            overrides.put("spring.ai.chat.client.enabled", "false");
            environment.getPropertySources().addFirst(new MapPropertySource("ebankBotOpenAiKeyCheck", overrides));
        }
    }

    @Override
    public int getOrder() {
        // Execute apres le chargement des fichiers application.properties / variables d'environnement
        return Ordered.LOWEST_PRECEDENCE;
    }
}
