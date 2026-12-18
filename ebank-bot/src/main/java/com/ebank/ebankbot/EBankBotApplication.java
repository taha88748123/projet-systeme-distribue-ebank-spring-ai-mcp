package com.ebank.ebankbot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Agent IA E-Bank (port 8083).
 *
 * Les auto-configurations du starter Discord (com.zgamelogic:spring-boot-starter-discord 5.0.4)
 * sont exclues par defaut car son bean DiscordBot tente de se connecter a Discord des le demarrage
 * (JDABuilder...awaitReady()). Elles sont re-importees conditionnellement par
 * DiscordEnabledConfiguration lorsque discord.bot.enabled=true.
 */
@SpringBootApplication(exclude = {
        com.zgamelogic.discord.components.DiscordBot.class,
        com.zgamelogic.discord.components.DiscordListener.class,
        com.zgamelogic.discord.components.DiscordDispatcher.class,
        com.zgamelogic.discord.services.IronWood.class
})
public class EBankBotApplication {

    public static void main(String[] args) {
        SpringApplication.run(EBankBotApplication.class, args);
    }
}
