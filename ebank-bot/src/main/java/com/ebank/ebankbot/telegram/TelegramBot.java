package com.ebank.ebankbot.telegram;

import com.ebank.ebankbot.agents.EBankAIAgent;
import com.ebank.ebankbot.agents.OpenAiNotConfiguredException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

/**
 * Bot Telegram E-Bank (Long Polling), actif uniquement si telegram.bot.enabled=true.
 *
 * Le starter telegrambots-spring-boot-starter 6.9.7.1 enregistre automatiquement
 * aupres de l'API Telegram tout bean Spring implementant LongPollingBot.
 */
@Component
@ConditionalOnProperty(name = "telegram.bot.enabled", havingValue = "true")
public class TelegramBot extends TelegramLongPollingBot {

    private static final Logger log = LoggerFactory.getLogger(TelegramBot.class);
    private static final int TELEGRAM_MAX_MESSAGE_LENGTH = 4096;

    @Value("${telegram.bot.name:}")
    private String botName;

    @Value("${telegram.bot.token:}")
    private String botToken;

    private final EBankAIAgent ebankAIAgent;

    public TelegramBot(EBankAIAgent ebankAIAgent) {
        this.ebankAIAgent = ebankAIAgent;
    }

    @Override
    public String getBotUsername() {
        return botName;
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update == null || !update.hasMessage()) {
            return;
        }
        Message message = update.getMessage();
        Long chatId = message.getChatId();
        String text = message.getText();

        if (text == null || text.isBlank()) {
            sendMessage(chatId, "Je ne traite que les messages texte pour le moment.");
            return;
        }

        String trimmed = text.trim();
        if ("/start".equals(trimmed) || "/help".equals(trimmed)) {
            sendMessage(chatId, "Bonjour ! Je suis l'assistant bancaire E-Bank. "
                    + "Posez-moi une question sur les clients ou les comptes bancaires "
                    + "(ex. : \"Quels sont les clients ?\", \"Donne-moi les comptes du client 1\").");
            return;
        }

        log.info("Message Telegram recu du chat {} : {}", chatId, trimmed);
        String conversationId = "telegram-" + chatId;
        try {
            String answer = ebankAIAgent.chat(trimmed, conversationId);
            sendMessage(chatId, answer == null || answer.isBlank()
                    ? "Je n'ai pas de reponse a vous fournir." : answer);
        } catch (OpenAiNotConfiguredException ex) {
            log.error("Cle OpenAI absente pour le bot Telegram : {}", ex.getMessage());
            sendMessage(chatId, "Le service IA n'est pas configure (cle OpenAI absente). "
                    + "Contactez l'administrateur de la banque.");
        } catch (Exception ex) {
            log.error("Erreur lors du traitement du message Telegram : {}", ex.getMessage(), ex);
            sendMessage(chatId, "Desole, une erreur est survenue lors du traitement de votre demande : "
                    + ex.getMessage());
        }
    }

    /**
     * Envoie un message texte au chat Telegram (tronque si necessaire, limite Telegram : 4096 caracteres).
     */
    private void sendMessage(Long chatId, String text) {
        String content = text;
        if (content.length() > TELEGRAM_MAX_MESSAGE_LENGTH) {
            content = content.substring(0, TELEGRAM_MAX_MESSAGE_LENGTH - 3) + "...";
        }
        try {
            execute(new SendMessage(String.valueOf(chatId), content));
        } catch (TelegramApiException ex) {
            log.error("Impossible d'envoyer le message Telegram au chat {} : {}", chatId, ex.getMessage());
        }
    }
}
