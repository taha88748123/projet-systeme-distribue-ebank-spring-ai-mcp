# ebank-bot — Agent IA E-Bank (Spring AI + MCP + REST + Telegram + Discord)

Module **Partie 2** du projet Systeme Distribue E-Bank.

- **Spring Boot 3.4.5**, **Java 17**, **Spring AI 1.0.0** (OpenAI `gpt-4o-mini` par defaut + client MCP SSE)
- Port : **8083**
- Chat REST : `POST /api/chat` et `GET /api/chat`
- Swagger UI : http://localhost:8083/swagger-ui.html
- Bots **Telegram** et **Discord** conditionnels (`telegram.bot.enabled` / `discord.bot.enabled`, `false` par defaut)

## Demarrage rapide

```powershell
# 1. Demarrer discovery-service, customer-service et ebank-service (Partie 1)
# 2. Definir la cle OpenAI (JAMAIS dans le code)
$env:OPENAI_API_KEY = "sk-..."

# 3. Lancer le bot
cd ebank-bot
mvn spring-boot:run
```

Tester :

```powershell
curl.exe -X POST http://localhost:8083/api/chat -H "Content-Type: application/json" `
  -d '{\"message\":\"Quels sont les clients de la banque ?\"}'

curl.exe "http://localhost:8083/api/chat?message=Donne-moi%20les%20comptes%20du%20client%201"
```

Sans `OPENAI_API_KEY`, le bot demarre quand meme et `POST /api/chat` renvoie HTTP 503 avec un message clair.

## Activation des bots

```powershell
# Telegram
$env:TELEGRAM_BOT_ENABLED = "true"
$env:TELEGRAM_BOT_NAME    = "mon_ebank_bot"
$env:TELEGRAM_BOT_TOKEN   = "123456:ABC..."

# Discord
$env:DISCORD_BOT_ENABLED = "true"
$env:DISCORD_TOKEN       = "MTIz..."
```

Voir le `README.md` a la racine du projet pour la documentation complete (MCP, Telegram, Discord, Docker, depannage).
