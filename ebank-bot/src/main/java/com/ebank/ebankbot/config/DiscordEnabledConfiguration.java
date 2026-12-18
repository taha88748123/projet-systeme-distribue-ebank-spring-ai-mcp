package com.ebank.ebankbot.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Active le starter Discord (com.zgamelogic:spring-boot-starter-discord 5.0.4) uniquement
 * lorsque discord.bot.enabled=true.
 *
 * Les classes d'auto-configuration du starter sont exclues dans EBankBotApplication
 * (sinon son bean DiscordBot tente une connexion JDA des le demarrage, meme sans token).
 * Ici on les re-importe conditionnellement : DiscordBot (connexion JDA + @DiscordController
 * dispatch), DiscordListener, DiscordDispatcher et IronWood.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "discord.bot.enabled", havingValue = "true")
@EnableConfigurationProperties(com.zgamelogic.discord.components.DiscordBotProperties.class)
@Import({
        com.zgamelogic.discord.components.DiscordBot.class,
        com.zgamelogic.discord.components.DiscordListener.class,
        com.zgamelogic.discord.components.DiscordDispatcher.class,
        com.zgamelogic.discord.services.IronWood.class
})
public class DiscordEnabledConfiguration {
}
