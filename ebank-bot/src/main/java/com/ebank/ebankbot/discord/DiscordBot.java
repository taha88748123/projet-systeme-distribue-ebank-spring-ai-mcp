package com.ebank.ebankbot.discord;

import com.ebank.ebankbot.agents.EBankAIAgent;
import com.zgamelogic.discord.annotations.DiscordController;
import com.zgamelogic.discord.annotations.DiscordMapping;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Bot Discord E-Bank, actif uniquement si discord.bot.enabled=true.
 *
 * Le starter com.zgamelogic:spring-boot-starter-discord 5.0.4 detecte les beans annotes
 * @DiscordController et route les evenements JDA vers les methodes @DiscordMapping.
 * Le bean est nomme explicitement "ebankDiscordBot" pour ne pas entrer en conflit
 * avec le bean com.zgamelogic.discord.components.DiscordBot du starter.
 */
@Component("ebankDiscordBot")
@DiscordController
@ConditionalOnProperty(name = "discord.bot.enabled", havingValue = "true")
public class DiscordBot {

    private static final Logger log = LoggerFactory.getLogger(DiscordBot.class);
    private static final int DISCORD_MAX_MESSAGE_LENGTH = 2000;

    private final EBankAIAgent ebankAIAgent;

    public DiscordBot(EBankAIAgent ebankAIAgent) {
        this.ebankAIAgent = ebankAIAgent;
    }

    @DiscordMapping
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) {
            return;
        }
        String query = event.getMessage().getContentRaw();
        if (query == null || query.isBlank()) {
            return;
        }

        String conversationId = "discord-" + event.getAuthor().getId();
        log.info("Message Discord recu de {} : {}", event.getAuthor().getName(), query);

        String response;
        try {
            response = ebankAIAgent.chat(query.trim(), conversationId);
        } catch (Exception ex) {
            log.error("Erreur lors du traitement du message Discord : {}", ex.getMessage(), ex);
            response = "Desole, une erreur est survenue lors du traitement de votre demande : "
                    + ex.getMessage();
        }

        if (response == null || response.isBlank()) {
            response = "Je n'ai pas de reponse a vous fournir.";
        }
        if (response.length() > DISCORD_MAX_MESSAGE_LENGTH) {
            response = response.substring(0, DISCORD_MAX_MESSAGE_LENGTH - 3) + "...";
        }
        event.getChannel().sendMessage(response).queue();
    }
}
