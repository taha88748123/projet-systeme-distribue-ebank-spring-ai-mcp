# Projet Systeme Distribue — E-Banking Microservices & Agent IA (Spring AI / MCP / Telegram / Discord)

Projet complet du module **Systemes Distribues** (ENSET) : construction d'un systeme bancaire
**E-Bank** en deux parties :

1. **Partie 1 — Socle microservices** : `customer-service`, `ebank-service` (communication
   **OpenFeign** + tolerance aux pannes **Resilience4j Circuit Breaker**), `gateway-service`
   (Spring Cloud Gateway), `discovery-service` (Eureka), documentation **Swagger-UI** et tests
   avec **Postman** / `curl`.
2. **Partie 2 — Agent IA & MCP** : exposition des fonctionnalites des microservices via le
   **Model Context Protocol (MCP)** avec **Spring AI 1.0.0**, developpement de l'agent IA
   `ebank-bot` (`ChatClient` OpenAI + client MCP + memoire de conversation), et acces au chatbot
   via **REST**, **Telegram** et **Discord**.

> Toutes les versions sont alignees sur la stack validee : **Java 17**, **Spring Boot 3.4.5**,
> **Spring Cloud 2024.0.1**, **Spring AI 1.0.0**, **springdoc 2.8.6**.

---

## Sommaire

1. [Presentation](#1-presentation)
2. [Stack technique](#2-stack-technique)
3. [Mapping consigne → realisation](#3-mapping-consigne--realisation)
4. [Architecture et ports](#4-architecture-et-ports)
5. [Structure du depot](#5-structure-du-depot)
6. [Prerequis et variables d'environnement](#6-prerequis-et-variables-denvironnement)
7. [Lancement en local](#7-lancement-en-local)
8. [API REST — endpoints et exemples curl](#8-api-rest--endpoints-et-exemples-curl)
9. [Tester avec Swagger-UI et Postman](#9-tester-avec-swagger-ui-et-postman)
10. [Scenario Resilience4j : fallback et Circuit Breaker](#10-scenario-resilience4j--fallback-et-circuit-breaker)
11. [Partie 2 — Serveurs MCP](#11-partie-2--serveurs-mcp)
12. [Partie 2 — Agent IA ebank-bot et chat REST](#12-partie-2--agent-ia-ebank-bot-et-chat-rest)
13. [Partie 2 — Bot Telegram](#13-partie-2--bot-telegram)
14. [Partie 2 — Bot Discord](#14-partie-2--bot-discord)
15. [Tests et builds Maven](#15-tests-et-builds-maven)
16. [Docker et Docker Compose](#16-docker-et-docker-compose)
17. [Depannage](#17-depannage)
18. [Remarques et limites](#18-remarques-et-limites)

---

## 1. Presentation

**E-Bank** est un systeme bancaire distribue compose de 5 modules Maven independants :

| Module | Role | Port |
|---|---|---|
| `discovery-service` | Annuaire **Eureka** (enregistrement et decouverte des services) | 8761 |
| `gateway-service` | **Passerelle API** Spring Cloud Gateway (routage, CORS, discovery locator) | 8080 |
| `customer-service` | Gestion des **clients** : API REST `/api/customers` + **serveur MCP** (4 outils) | 8081 |
| `ebank-service` | Gestion des **comptes bancaires** : API REST `/api/accounts` + **OpenFeign** + **Resilience4j** + **serveur MCP** (5 outils) | 8082 |
| `ebank-bot` | **Agent IA** Spring AI (OpenAI `gpt-4o-mini`) + **client MCP** + chat **REST** + bots **Telegram** et **Discord** | 8083 |

Fonctionnalites couvertes :

- CRUD complet des clients et des comptes bancaires, validation Bean Validation, gestion
  centralisee des erreurs (400 / 404 / 503 / 500), documentation OpenAPI.
- Communication inter-services declarative avec **OpenFeign** + **Spring Cloud LoadBalancer** +
  **Eureka**.
- **Circuit Breaker Resilience4j** sur les appels a `customer-service` avec methodes fallback
  (client de secours `"Service client indisponible (fallback)"`), etats exposes par Actuator.
- **Serveurs MCP** exposes par `customer-service` et `ebank-service` (transport SSE), testes avec un
  client MCP.
- **Agent IA** conversationnel (memoire par `conversationId`) qui interroge les microservices via
  MCP ; expose via REST (`/api/chat`), Telegram (Long Polling) et Discord (JDA).
- **Dockerfiles** + `docker-compose.yml` (Partie 1 + profil `ai` pour la Partie 2).

---

## 2. Stack technique

| Domaine | Technologies / versions |
|---|---|
| Langage / build | **Java 17** (Temurin 17.0.17), **Maven 3.9.x** |
| Framework | **Spring Boot 3.4.5** (`spring-boot-starter-parent`) |
| Microservices | Spring Web, Spring Data JPA, Bean Validation, Spring Boot Actuator |
| Decouverte / Gateway | **Spring Cloud 2024.0.1** : Eureka Server/Client, **Spring Cloud Gateway 4.2.1**, LoadBalancer |
| Communication | **OpenFeign 4.2.1** (`spring-cloud-starter-openfeign`) |
| Resilience | **Resilience4j 2.2.0** via `spring-cloud-starter-circuitbreaker-resilience4j` 3.2.1 + `spring-boot-starter-aop` |
| Documentation | **springdoc-openapi 2.8.6** (webmvc-ui pour les services, webflux-ui pour la gateway) |
| Base de donnees | **H2** en memoire (dev / tests) |
| IA | **Spring AI 1.0.0** : `spring-ai-starter-model-openai`, `spring-ai-starter-mcp-client`, `spring-ai-starter-mcp-server-webmvc` |
| LLM | OpenAI **gpt-4o-mini** (cle uniquement via variable d'environnement) |
| Bots | Telegram `telegrambots-spring-boot-starter` **6.9.7.1**, Discord `com.zgamelogic:spring-boot-starter-discord` **5.0.4** (JDA 6.0.0) |
| Outils | Lombok, JUnit 5, Mockito, AssertJ, MockMvc, `@DataJpaTest`, `@WebMvcTest` |
| Conteneurs | Dockerfiles `eclipse-temurin:17-jre`, `docker-compose.yml` |

---

## 3. Mapping consigne → realisation

### Partie 1

| Consigne | Realisation |
|---|---|
| Developper le service `Customer-Service` | `customer-service/` : CRUD `/api/customers`, H2, validation, DTO, `GlobalExceptionHandler`, Swagger, seed de 3 clients, tests `@DataJpaTest` + `@WebMvcTest` + Mockito |
| Developper le service `EBank-Service` | `ebank-service/` : CRUD `/api/accounts`, entite `BankAccount` (`AccountType`, `customer @Transient`), DTO, Swagger, tests Mockito + `@WebMvcTest` |
| Communication avec **OpenFeign** | `CustomerRestClient` (`@FeignClient(name="customer-service", path="/api/customers")`), `@EnableFeignClients`, LoadBalancer + Eureka |
| Fault Tolerance **Circuit Breaker Resilience4j** | `@CircuitBreaker(name="customerService", fallbackMethod=...)` sur `getAccountById`, `createAccount`, `updateAccount` + configuration `resilience4j.circuitbreaker.instances.customerService.*` + Actuator `circuitbreakers` |
| Developper la **gateway** | `gateway-service/` : routes `/api/customers/** → lb://customer-service`, `/api/accounts/** → lb://ebank-service`, discovery locator, CORS, springdoc webflux |
| Developper le **Discovery Service** | `discovery-service/` : `@EnableEurekaServer`, port 8761 |
| Tester avec **Postman** et **Swagger-UI** | Swagger UI sur chaque service, scenarios detailles ci-dessous (section 9) et exemples `curl` (section 8) |

### Partie 2

| Consigne | Realisation |
|---|---|
| Developper l'**Agent AI** base sur Spring AI | `ebank-bot/` : `EBankAIAgent` (`ChatClient.Builder` auto-configure, system prompt, `MessageChatMemoryAdvisor`, memoire de conversation, outils MCP) |
| Exposer les fonctionnalites des microservices via **MCP** | `customer-service` : `CustomerMcpTools` (4 `@Tool`) ; `ebank-service` : `BankAccountMcpTools` (5 `@Tool`) ; `McpConfig` (`MethodToolCallbackProvider`) ; serveurs MCP SSE `/sse` + `/mcp/message` |
| Tester les microservices via **MCP Client** | Teste avec un client MCP SSE (`initialize` + `tools/list` + `tools/call`) et via le client MCP de `ebank-bot` (logs de connexion aux 2 serveurs) |
| Connecter le chatbot aux microservices avec MCP | `spring-ai-starter-mcp-client` : connexions SSE `customerService` (8081) et `ebankService` (8082), `toolcallback.enabled=true` |
| Tester le chatbot avec un **client REST** | `ChatController` : `POST /api/chat` et `GET /api/chat` (Swagger inclus) |
| Tester avec un client **Telegram** | `TelegramBot` (Long Polling, conditionnel `telegram.bot.enabled`) |
| Tester avec un client **Discord** | `DiscordBot` (`@DiscordController` / `@DiscordMapping`, conditionnel `discord.bot.enabled`) |

---

## 4. Architecture et ports

```mermaid
flowchart LR
    subgraph Canaux["Canaux"]
        REST["REST /api/chat"]
        TG["Telegram"]
        DC["Discord"]
    end
    subgraph P2["Partie 2"]
        BOT["ebank-bot :8083<br/>Spring AI + client MCP"]
        LLM["OpenAI API<br/>gpt-4o-mini"]
    end
    subgraph P1["Partie 1"]
        GW["gateway-service :8080"]
        CS["customer-service :8081<br/>REST + MCP server"]
        ES["ebank-service :8082<br/>REST + MCP server"]
        DISC["discovery-service :8761<br/>Eureka"]
    end
    REST --> BOT
    TG --> BOT
    DC --> BOT
    BOT <--> LLM
    BOT -->|"MCP SSE"| CS
    BOT -->|"MCP SSE"| ES
    GW -->|"/api/customers/**"| CS
    GW -->|"/api/accounts/**"| ES
    ES -->|"OpenFeign + Resilience4j"| CS
    CS -.-> DISC
    ES -.-> DISC
    GW -.-> DISC
```

- Documentation d'architecture detaillee : [`docs/architecture.md`](docs/architecture.md)
- Diagrammes PlantUML : [`docs/diagrams/`](docs/diagrams/)
  - `architecture-partie1.puml`, `architecture-partie2.puml`
  - `class-diagram.puml`
  - `sequence-resilience4j.puml`, `sequence-chat-mcp.puml`

### URLs utiles

| Service | URL directe | Via la gateway (8080) |
|---|---|---|
| Eureka Dashboard | <http://localhost:8761> | — |
| Swagger customer-service | <http://localhost:8081/swagger-ui.html> | — |
| Swagger ebank-service | <http://localhost:8082/swagger-ui.html> | — |
| Swagger gateway-service | <http://localhost:8080/swagger-ui.html> | — |
| Swagger ebank-bot | <http://localhost:8083/swagger-ui.html> | — |
| OpenAPI JSON | `/v3/api-docs` sur chaque service | `/v3/api-docs` |
| Clients REST | `http://localhost:8081/api/customers` | `http://localhost:8080/api/customers` |
| Comptes REST | `http://localhost:8082/api/accounts` | `http://localhost:8080/api/accounts` |
| Chat IA | `http://localhost:8083/api/chat` | — |
| MCP customer-service | `http://localhost:8081/sse` (+ `POST /mcp/message`) | — |
| MCP ebank-service | `http://localhost:8082/sse` (+ `POST /mcp/message`) | — |
| Actuator ebank (circuit breakers) | `http://localhost:8082/actuator/circuitbreakers` | — |
| Console H2 | <http://localhost:8081/h2-console> / <http://localhost:8082/h2-console> | — |

---

## 5. Structure du depot

```text
Projet-Systeme-Distribue/
├── README.md
├── .gitignore
├── docker-compose.yml
├── docs/
│   ├── architecture.md
│   └── diagrams/
│       ├── architecture-partie1.puml
│       ├── architecture-partie2.puml
│       ├── class-diagram.puml
│       ├── sequence-resilience4j.puml
│       └── sequence-chat-mcp.puml
├── discovery-service/                 # Eureka Server (8761)
│   ├── pom.xml, Dockerfile
│   └── src/main/java/com/ebank/discoveryservice/DiscoveryServiceApplication.java
├── gateway-service/                   # Spring Cloud Gateway (8080)
│   ├── pom.xml, Dockerfile
│   └── src/main/java/com/ebank/gatewayservice/GatewayServiceApplication.java
├── customer-service/                  # Clients + MCP (8081)
│   ├── pom.xml, Dockerfile
│   └── src/main/java/com/ebank/customerservice/
│       ├── CustomerServiceApplication.java
│       ├── entities/Customer.java
│       ├── dto/ (CustomerRequestDTO, CustomerResponseDTO, ErrorResponse)
│       ├── repository/CustomerRepository.java
│       ├── service/CustomerService.java
│       ├── web/ (CustomerRestController, GlobalExceptionHandler)
│       ├── mcp/CustomerMcpTools.java
│       └── config/ (McpConfig, OpenApiConfig, SeedDataConfig)
├── ebank-service/                     # Comptes + Feign + Resilience4j + MCP (8082)
│   ├── pom.xml, Dockerfile
│   └── src/main/java/com/ebank/ebankservice/
│       ├── EBankServiceApplication.java
│       ├── entities/ (BankAccount, AccountType)
│       ├── model/Customer.java
│       ├── dto/ (BankAccountRequestDTO, BankAccountResponseDTO, ErrorResponse)
│       ├── repository/BankAccountRepository.java
│       ├── feign/CustomerRestClient.java
│       ├── service/EBankService.java
│       ├── exception/ (AccountNotFoundException, CustomerNotFoundException, CustomerServiceUnavailableException)
│       ├── web/ (EBankRestController, GlobalExceptionHandler)
│       ├── mcp/BankAccountMcpTools.java
│       └── config/ (McpConfig, OpenApiConfig, SeedDataConfig)
└── ebank-bot/                         # Agent IA + MCP client + REST + Telegram + Discord (8083)
    ├── pom.xml, Dockerfile, README.md
    └── src/main/java/com/ebank/ebankbot/
        ├── EBankBotApplication.java
        ├── agents/ (EBankAIAgent, OpenAiNotConfiguredException)
        ├── web/ (ChatController, ChatRequest, ChatResponse, ChatExceptionHandler, ErrorResponse)
        ├── telegram/TelegramBot.java
        ├── discord/DiscordBot.java
        └── config/ (OpenAiKeyEnvironmentPostProcessor, DiscordEnabledConfiguration)
```

---

## 6. Prerequis et variables d'environnement

### Prerequis

- **JDK 17** (`java -version` → 17.x)
- **Maven 3.9+**
- Optionnel : Node.js (MCP Inspector), Docker Desktop (non necessaire pour le lancement local)
- Pour la Partie 2 : une cle API OpenAI valide

### ⚠️ Cle OpenAI — jamais en dur

La cle presente dans l'enonce a circule en clair : **ne l'utilisez pas telle quelle, regenerez-en
une nouvelle** sur <https://platform.openai.com/api-keys>. Elle ne doit **jamais** apparaitre dans
le code, `application.properties`, `pom.xml`, le `README` ou un fichier versionne.

Dans le code : `spring.ai.openai.api-key=${OPENAI_API_KEY:}` (valeur par defaut vide).

```powershell
# PowerShell (session courante)
$env:OPENAI_API_KEY = "sk-..."

# Bash / macOS / Linux
export OPENAI_API_KEY="sk-..."
```

Sans cle, `ebank-bot` demarre quand meme et `POST/GET /api/chat` renvoie **HTTP 503** avec un
message clair invitant a definir `OPENAI_API_KEY`.

### Tableau des variables d'environnement

| Variable | Module(s) | Defaut | Description |
|---|---|---|---|
| `OPENAI_API_KEY` | `ebank-bot` | *(vide)* | Cle API OpenAI (obligatoire pour le chat) |
| `OPENAI_MODEL` | `ebank-bot` | `gpt-4o-mini` | Modele OpenAI utilise |
| `EUREKA_URL` | customer, ebank, gateway, bot | `http://localhost:8761/eureka/` | URL Eureka (Docker : `http://discovery-service:8761/eureka/`) |
| `EUREKA_REGISTER` | `customer-service` | `true` | Desactiver l'enregistrement Eureka (`false`) pour un lancement isole |
| `EUREKA_CLIENT_ENABLED` | `ebank-bot` | `false` | Active le client Eureka du bot (optionnel, inutile car MCP utilise des URL directes) |
| `CUSTOMER_SERVICE_URL` | `ebank-bot` | `http://localhost:8081` | URL de base du serveur MCP customer-service |
| `EBANK_SERVICE_URL` | `ebank-bot` | `http://localhost:8082` | URL de base du serveur MCP ebank-service |
| `TELEGRAM_BOT_ENABLED` | `ebank-bot` | `false` | Active le bot Telegram (`telegram.bot.enabled=true`) |
| `TELEGRAM_BOT_NAME` | `ebank-bot` | *(vide)* | Username du bot Telegram (sans `@`) |
| `TELEGRAM_BOT_TOKEN` | `ebank-bot` | *(vide)* | Token fourni par @BotFather |
| `DISCORD_BOT_ENABLED` | `ebank-bot` | `false` | Active le bot Discord (`discord.bot.enabled=true`) |
| `DISCORD_TOKEN` | `ebank-bot` | *(vide)* | Token du bot Discord |

---

## 7. Lancement en local

### 7.1 Construire les 5 modules

```powershell
cd "C:\Users\taha\Downloads\Systeme Decisionnel\Projet-Systeme-Distribue"
foreach ($m in "discovery-service","gateway-service","customer-service","ebank-service","ebank-bot") {
    Push-Location $m; mvn -B -q -DskipTests package; Pop-Location
}
```

Chaque module produit `target/<module>-0.0.1-SNAPSHOT.jar`.

### 7.2 Partie 1 — ordre de demarrage

Ouvrir **4 terminaux** (ou utiliser `Start-Process java -jar ...`) dans l'ordre suivant :

```powershell
# Terminal 1 - Discovery Service (Eureka) : http://localhost:8761
cd discovery-service
mvn spring-boot:run
# ou : java -jar target/discovery-service-0.0.1-SNAPSHOT.jar

# Terminal 2 - Customer Service : http://localhost:8081
cd customer-service
mvn spring-boot:run

# Terminal 3 - EBank Service : http://localhost:8082
cd ebank-service
mvn spring-boot:run

# Terminal 4 - Gateway Service : http://localhost:8080
cd gateway-service
mvn spring-boot:run
```

Attendre ~30 secondes puis verifier sur <http://localhost:8761> que `CUSTOMER-SERVICE`,
`EBANK-SERVICE` et `GATEWAY-SERVICE` sont `UP` (les clients Eureka peuvent mettre jusqu'a 30 s
pour s'enregistrer).

> Astuce tests isoles : pour demarrer `customer-service` sans Eureka, utiliser
> `--eureka.client.register-with-eureka=false --eureka.client.fetch-registry=false` (ou
> `$env:EUREKA_REGISTER="false"`). Attention : `ebank-service` a besoin d'Eureka (ou d'une
> configuration Feign alternative) pour resoudre `customer-service`.

### 7.3 Partie 2 — demarrer l'agent IA

Les microservices `customer-service` (8081) et `ebank-service` (8082) doivent etre demarres
**avant** `ebank-bot` (le client MCP se connecte a leurs serveurs SSE au demarrage).

```powershell
# Terminal 5 - Agent IA
$env:OPENAI_API_KEY = "sk-..."      # ne jamais ecrire la cle dans un fichier
cd ebank-bot
mvn spring-boot:run
# ou : java -jar target/ebank-bot-0.0.1-SNAPSHOT.jar
```

Logs attendus au demarrage :

```text
MCP client ... Server response ... Info: Implementation[name=ebank-service-mcp, version=1.0.0]
MCP client ... Server response ... Info: Implementation[name=customer-service-mcp, version=1.0.0]
EBankAIAgent : Agent IA E-Bank initialise avec 1 fournisseur(s) d'outils MCP.
Tomcat started on port 8083 (http)
```

Sans cle OpenAI, on obtient :

```text
EBankAIAgent : Cle OpenAI absente (variable d'environnement OPENAI_API_KEY) : l'agent IA est demarre mais /api/chat renverra une erreur 503 ...
```

> Si vous voulez demarrer `ebank-bot` sans les microservices (pour tester uniquement le demarrage
> ou Swagger), ajouter `--spring.ai.mcp.client.enabled=false`.

---

## 8. API REST — endpoints et exemples curl

Les exemples ci-dessous utilisent `curl.exe` (disponible sous Windows 10/11). Sous PowerShell,
les corps JSON sont passes entre guillemets simples `'...'`.

### 8.1 Customer-Service (`http://localhost:8081/api/customers`)

| Methode | URL | Description | Codes |
|---|---|---|---|
| `GET` | `/api/customers` | Liste tous les clients | 200 |
| `GET` | `/api/customers/{id}` | Client par identifiant | 200 / 404 |
| `POST` | `/api/customers` | Cree un client (`{"name","email"}`) | 201 / 400 |
| `PUT` | `/api/customers/{id}` | Met a jour un client | 200 / 400 / 404 |
| `DELETE` | `/api/customers/{id}` | Supprime un client | 204 / 404 |
| `GET` | `/api/customers/search?keyword=...` | Recherche nom/email (insensible a la casse) | 200 |

```powershell
# Lister les clients (jeu de donnees initial : John Doe, Jane Smith, Rachid Alaoui)
curl.exe -s http://localhost:8081/api/customers

# Recuperer le client 1
curl.exe -s http://localhost:8081/api/customers/1

# Creer un client
curl.exe -s -X POST http://localhost:8081/api/customers `
  -H "Content-Type: application/json" `
  -d '{"name":"Alice Martin","email":"alice.martin@ebank.com"}'

# Mettre a jour le client 4
curl.exe -s -X PUT http://localhost:8081/api/customers/4 `
  -H "Content-Type: application/json" `
  -d '{"name":"Alice Martin Dupont","email":"alice.dupont@ebank.com"}'

# Rechercher "alice"
curl.exe -s "http://localhost:8081/api/customers/search?keyword=alice"

# Supprimer le client 4
curl.exe -s -i -X DELETE http://localhost:8081/api/customers/4

# Client inexistant -> 404
curl.exe -s -i http://localhost:8081/api/customers/999

# Validation -> 400 (name vide, email invalide)
curl.exe -s -i -X POST http://localhost:8081/api/customers `
  -H "Content-Type: application/json" `
  -d '{"name":"","email":"pas-un-email"}'
```

### 8.2 EBank-Service (`http://localhost:8082/api/accounts`)

| Methode | URL | Description | Codes |
|---|---|---|---|
| `GET` | `/api/accounts` | Liste tous les comptes | 200 |
| `GET` | `/api/accounts/{id}` | Compte par id, **enrichi avec le client** (Feign + Circuit Breaker) | 200 / 404 |
| `GET` | `/api/accounts/by-customer/{customerId}` | Comptes d'un client | 200 |
| `POST` | `/api/accounts` | Cree un compte apres verification du client via Feign | 201 / 400 / 404 / 503 |
| `PUT` | `/api/accounts/{id}` | Met a jour un compte (client revalide) | 200 / 400 / 404 / 503 |
| `DELETE` | `/api/accounts/{id}` | Supprime un compte | 204 / 404 |

```powershell
# Lister les comptes
curl.exe -s http://localhost:8082/api/accounts

# Compte 1 enrichi avec le client (John Doe) via OpenFeign
curl.exe -s http://localhost:8082/api/accounts/1
# -> {"id":1,"balance":15000.0,"createdAt":"...","currency":"EUR","type":"CURRENT",
#     "customerId":1,"customer":{"id":1,"name":"John Doe","email":"john.doe@ebank.com"}}

# Comptes du client 1
curl.exe -s http://localhost:8082/api/accounts/by-customer/1

# Creer un compte pour le client 1
curl.exe -s -X POST http://localhost:8082/api/accounts `
  -H "Content-Type: application/json" `
  -d '{"balance":5000.0,"currency":"EUR","type":"SAVINGS","customerId":1}'

# Mettre a jour le compte 5
curl.exe -s -X PUT http://localhost:8082/api/accounts/5 `
  -H "Content-Type: application/json" `
  -d '{"balance":7500.0,"currency":"EUR","type":"CURRENT","customerId":1}'

# Supprimer le compte 5
curl.exe -s -i -X DELETE http://localhost:8082/api/accounts/5

# Creer un compte pour un client inexistant -> 404
curl.exe -s -i -X POST http://localhost:8082/api/accounts `
  -H "Content-Type: application/json" `
  -d '{"balance":1000.0,"currency":"EUR","type":"CURRENT","customerId":999}'

# Validation -> 400 (solde negatif, type invalide)
curl.exe -s -i -X POST http://localhost:8082/api/accounts `
  -H "Content-Type: application/json" `
  -d '{"balance":-5.0,"currency":"","type":"INCONNU","customerId":null}'
```

### 8.3 Via la gateway (`http://localhost:8080`)

La gateway route `/api/customers/**` vers `lb://customer-service` et `/api/accounts/**` vers
`lb://ebank-service` (chemins conserves) :

```powershell
curl.exe -s http://localhost:8080/api/customers
curl.exe -s http://localhost:8080/api/customers/1
curl.exe -s http://localhost:8080/api/accounts
curl.exe -s http://localhost:8080/api/accounts/1
curl.exe -s -X POST http://localhost:8080/api/customers `
  -H "Content-Type: application/json" `
  -d '{"name":"Bob Via Gateway","email":"bob.gateway@ebank.com"}'
```

Routage dynamique (discovery locator), exemples avec le prefixe du service en minuscules :
`http://localhost:8080/customer-service/api/customers`,
`http://localhost:8080/ebank-service/api/accounts`.
Actuator gateway : `http://localhost:8080/actuator/gateway/routes`.

### 8.4 Format des erreurs

Toutes les API renvoient un JSON homogene :

```json
{
  "timestamp": "2026-12-17T18:23:37.438Z",
  "status": 404,
  "error": "Not Found",
  "message": "Compte bancaire introuvable avec l'identifiant : 999",
  "path": "/api/accounts/999"
}
```

Pour les erreurs de validation (400), un champ `fieldErrors` est ajoute :

```json
{
  "timestamp": "...",
  "status": 400,
  "error": "Bad Request",
  "message": "Donnees invalides",
  "path": "/api/customers",
  "fieldErrors": { "name": "Le nom du client est obligatoire", "email": "Le format de l'email est invalide" }
}
```

---

## 9. Tester avec Swagger-UI et Postman

### Swagger-UI

| Service | Swagger UI | OpenAPI JSON |
|---|---|---|
| customer-service | <http://localhost:8081/swagger-ui.html> | <http://localhost:8081/v3/api-docs> |
| ebank-service | <http://localhost:8082/swagger-ui.html> | <http://localhost:8082/v3/api-docs> |
| gateway-service | <http://localhost:8080/swagger-ui.html> | <http://localhost:8080/v3/api-docs> |
| ebank-bot | <http://localhost:8083/swagger-ui.html> | <http://localhost:8083/v3/api-docs> |

Depuis Swagger-UI, utiliser **"Try it out"** sur chaque operation (`GET /api/customers`,
`POST /api/customers`, `GET /api/accounts/{id}`, `POST /api/accounts`, ...), puis **"Execute"**.
La documentation est annotee avec `@Tag`, `@Operation`, `@Schema` et `@Parameter`.

### Postman

1. Demarrer les services puis ouvrir Postman.
2. **Importer l'OpenAPI** : `Import` → coller l'URL `http://localhost:8081/v3/api-docs`
   (ou `8082`, `8083`) → Postman genere automatiquement une collection de requetes.
3. Ou creer une collection manuelle **E-Bank** avec les variables `gateway=http://localhost:8080`,
   `customer=http://localhost:8081`, `ebank=http://localhost:8082`, `bot=http://localhost:8083`.

Scenario de test conseille (Partie 1) :

| # | Requete | Attendu |
|---|---|---|
| 1 | `GET {{customer}}/api/customers` | 200, 3 clients (John, Jane, Rachid) |
| 2 | `POST {{customer}}/api/customers` `{"name":"Test Postman","email":"test@ebank.com"}` | 201, `id` genere |
| 3 | `GET {{gateway}}/api/customers/{id}` | 200 via gateway + Eureka |
| 4 | `PUT {{customer}}/api/customers/{id}` | 200, valeurs modifiees |
| 5 | `GET {{customer}}/api/customers/search?keyword=postman` | 200, 1 client |
| 6 | `GET {{ebank}}/api/accounts/1` | 200, `customer.name = "John Doe"` (Feign OK) |
| 7 | `POST {{ebank}}/api/accounts` `{"balance":1000,"currency":"EUR","type":"CURRENT","customerId":1}` | 201 |
| 8 | `POST {{ebank}}/api/accounts` avec `customerId: 999` | 404 |
| 9 | `POST {{ebank}}/api/accounts` avec solde negatif | 400 + `fieldErrors` |
| 10 | `DELETE {{ebank}}/api/accounts/{id}` | 204 |
| 11 | `DELETE {{customer}}/api/customers/{id}` | 204 |

Scenario Partie 2 (chat REST) :

| # | Requete | Attendu |
|---|---|---|
| 1 | `POST {{bot}}/api/chat` `{"message":"Quels sont les clients de la banque ?"}` | 200, `answer` citant les clients (outil MCP `listCustomers`) |
| 2 | `POST {{bot}}/api/chat` `{"message":"Donne-moi les comptes du client 1","conversationId":"conv-1"}` | 200, comptes du client 1 (`getAccountsByCustomer`) |
| 3 | `POST {{bot}}/api/chat` `{"message":"Bonjour"}` sans cle OpenAI | 503, message clair sur `OPENAI_API_KEY` |
| 4 | `POST {{bot}}/api/chat` `{"message":""}` | 400, `fieldErrors.message` |
| 5 | `GET {{bot}}/api/chat?message=Quels%20sont%20les%20clients%20%3F` | 200, `answer` |

---

## 10. Scenario Resilience4j : fallback et Circuit Breaker

### Configuration appliquee (`ebank-service/src/main/resources/application.properties`)

```properties
resilience4j.circuitbreaker.instances.customerService.sliding-window-type=COUNT_BASED
resilience4j.circuitbreaker.instances.customerService.sliding-window-size=10
resilience4j.circuitbreaker.instances.customerService.minimum-number-of-calls=5
resilience4j.circuitbreaker.instances.customerService.failure-rate-threshold=50
resilience4j.circuitbreaker.instances.customerService.wait-duration-in-open-state=15s
resilience4j.circuitbreaker.instances.customerService.permitted-number-of-calls-in-half-open-state=3
resilience4j.circuitbreaker.instances.customerService.automatic-transition-from-open-to-half-open-enabled=true
resilience4j.circuitbreaker.instances.customerService.register-health-indicator=true
```

Le circuit s'ouvre quand au moins **5 appels** ont ete enregistres dans la fenetre et que le taux
d'echec atteint **50 %**. Il passe automatiquement en `HALF_OPEN` apres **15 s**, autorise
**3 appels de test**, puis se referme (`CLOSED`) si les appels reussissent.

### Etapes de test manuel

1. Demarrer `discovery-service`, `customer-service`, `ebank-service`, `gateway-service`.
2. Appeler `GET http://localhost:8082/api/accounts/1` (2 fois par exemple) : le client est enrichi
   (`"customer":{"id":1,"name":"John Doe","email":"john.doe@ebank.com"}`), l'etat du circuit est
   `CLOSED` (`GET http://localhost:8082/actuator/circuitbreakers`).
3. **Arreter `customer-service`** (Ctrl+C dans son terminal, ou
   `Stop-Process -Name java` cible sur son PID). Attendre quelques secondes que Eureka le retire
   (ou pas : l'appel Feign echoue de toute facon).
4. Appeler plusieurs fois `GET http://localhost:8082/api/accounts/1` :

```powershell
1..7 | ForEach-Object { curl.exe -s http://localhost:8082/api/accounts/1; Write-Output "" }
```

Reponse obtenue (fallback) :

```json
{"id":1,"balance":15000.0,"createdAt":"2026-12-17","currency":"EUR","type":"CURRENT",
 "customerId":1,"customer":{"id":1,"name":"Service client indisponible (fallback)","email":"N/A"}}
```

Les premiers appels prennent ~2 s (`connect-timeout` Feign = 2000 ms), puis lorsque le circuit est
**OPEN**, les appels suivants sont immediats (quelques ms) et passent directement par le fallback.

5. Verifier l'etat du circuit :

```powershell
curl.exe -s http://localhost:8082/actuator/circuitbreakers
```

```json
{"circuitBreakers":{"customerService":{
  "failureRate":"100.0%","slowCallRate":"0.0%","failureRateThreshold":"50.0%",
  "slowCallRateThreshold":"100.0%","bufferedCalls":5,"failedCalls":5,
  "notPermittedCalls":2,"state":"OPEN"}}}
```

6. Verifier les autres cas :

```powershell
# Compte inexistant -> 404 (le fallback rejoue AccountNotFoundException)
curl.exe -s -i http://localhost:8082/api/accounts/999

# Creation de compte pendant que customer-service est indisponible / circuit ouvert -> 503
curl.exe -s -i -X POST http://localhost:8082/api/accounts `
  -H "Content-Type: application/json" `
  -d '{"balance":5000.0,"currency":"EUR","type":"CURRENT","customerId":1}'
# -> {"status":503,"error":"Service Unavailable",
#     "message":"Service client indisponible : impossible de verifier le client 1 lors de la creation du compte (customer-service arrete ou circuit ouvert)."}
```

7. **Retablissement** : redemarrer `customer-service`, attendre ~15 s (passage automatique en
   `HALF_OPEN`), puis rappeler `GET http://localhost:8082/api/accounts/1` 3 a 4 fois : les reponses
   redeviennent enrichies avec `John Doe` et le circuit repasse `CLOSED` :

```json
{"circuitBreakers":{"customerService":{"failureRate":"-1.0%", ... ,"state":"CLOSED"}}}
```

> Resultats effectivement observes lors de la validation du projet : fallback en ~2 s sur les 3
> premiers echecs, ouverture du circuit (`failedCalls:3`, `notPermittedCalls:4`, `state:OPEN`),
> 404 sur compte inexistant, 503 sur creation, puis `CLOSED` et enrichissement `John Doe` apres
> redemarrage de `customer-service`.

Autres endpoints Actuator de `ebank-service` : `GET /actuator/health` (details + etat des circuit
breakers), `GET /actuator/metrics` (metriques Micrometer, dont `resilience4j.circuitbreaker.*`).

---

## 11. Partie 2 — Serveurs MCP

### 11.1 Spring AI 1.0.0 : transport SSE

Verification effectuee dans les jars Spring AI 1.0.0 (`spring-ai-autoconfigure-mcp-server-1.0.0.jar`,
`spring-ai-autoconfigure-mcp-client-1.0.0.jar`, `spring-ai-model-1.0.0.jar`) :

- Le serveur MCP WebMVC de Spring AI **1.0.0** repose sur `WebMvcSseServerTransportProvider` :
  transport **SSE** uniquement.
- Proprietes serveur reellement supportees :
  `spring.ai.mcp.server.name`, `spring.ai.mcp.server.version`, `spring.ai.mcp.server.type`,
  `spring.ai.mcp.server.sse-endpoint` (defaut `/sse`),
  `spring.ai.mcp.server.sse-message-endpoint` (defaut `/mcp/message`).
  Il n'existe **pas** de propriete `spring.ai.mcp.server.protocol` en 1.0.0 (ni de transport
  Streamable HTTP cote serveur WebMVC).
- Le client MCP 1.0.0 supporte **SSE** (`spring.ai.mcp.client.sse.connections.<nom>.url` +
  `.sse-endpoint`) et stdio.

### 11.2 Outils MCP exposes

**customer-service** (`CustomerMcpTools`, `@Component`, `MethodToolCallbackProvider`) :

| Outil | Parametres | Retour |
|---|---|---|
| `listCustomers` | — | `List<CustomerResponseDTO>` |
| `getCustomerById` | `id` (Long) | `CustomerResponseDTO` |
| `searchCustomers` | `keyword` (String) | `List<CustomerResponseDTO>` |
| `createCustomer` | `name` (String), `email` (String) | `CustomerResponseDTO` |

**ebank-service** (`BankAccountMcpTools`, `@Component`, `MethodToolCallbackProvider`) :

| Outil | Parametres | Retour |
|---|---|---|
| `listAccounts` | — | `List<BankAccountResponseDTO>` |
| `getAccountById` | `id` (Long) | `BankAccountResponseDTO` (client enrichi via Feign/CB) |
| `getAccountsByCustomer` | `customerId` (Long) | `List<BankAccountResponseDTO>` |
| `createAccount` | `balance` (double), `currency` (String), `type` (`CURRENT` ou `SAVINGS`), `customerId` (Long) | `BankAccountResponseDTO` |
| `deleteAccount` | `id` (Long) | message de confirmation (String) |

URL MCP :

- customer-service : `http://localhost:8081/sse` (evenements SSE) et `POST http://localhost:8081/mcp/message`
- ebank-service : `http://localhost:8082/sse` et `POST http://localhost:8082/mcp/message`

### 11.3 Tester les microservices via un client MCP

#### Option A — MCP Inspector (officiel)

```powershell
npx @modelcontextprotocol/inspector
```

Dans l'interface Inspector (par defaut <http://localhost:6274>) :

1. Transport : **SSE**.
2. URL : `http://localhost:8081/sse` → cliquer **Connect** → onglet **Tools** → **List Tools** :
   `listCustomers`, `getCustomerById`, `searchCustomers`, `createCustomer` apparaissent.
3. Cliquer sur `listCustomers` → **Run Tool** : le resultat JSON contient les 3 clients.
4. Refaire la meme operation avec `http://localhost:8082/sse` : `listAccounts`,
   `getAccountById`, `getAccountsByCustomer`, `createAccount`, `deleteAccount`.
5. Tester par exemple `getAccountById` avec `{"id": 1}` (retourne le compte + `John Doe`) ou
   `createAccount` avec `{"balance": 2000, "currency": "EUR", "type": "SAVINGS", "customerId": 1}`.

#### Option B — client MCP SSE minimal (Node.js) / logs de ebank-bot

Lors de la validation du projet, un client MCP SSE minimal a ete utilise : connexion a `/sse`,
reception de l'endpoint `/mcp/message?sessionId=...`, envoi de `initialize`, de
`notifications/initialized`, puis `tools/list` et `tools/call`. Resultats :

```text
=== MCP customer-service (http://localhost:8081) ===
SERVER: {"name":"customer-service-mcp","version":"1.0.0"}
TOOLS: listCustomers, getCustomerById, createCustomer, searchCustomers
CALL RESULT: {"content":[{"type":"text","text":"[{\"id\":1,\"name\":\"John Doe\",...}]"}],"isError":false}

=== MCP ebank-service (http://localhost:8082) ===
SERVER: {"name":"ebank-service-mcp","version":"1.0.0"}
TOOLS: listAccounts, getAccountById, getAccountsByCustomer, createAccount, deleteAccount
CALL RESULT: {"content":[{"type":"text","text":"[{\"id\":1,\"balance\":15000.0,...}]"}],"isError":false}
```

Le client MCP integre a `ebank-bot` se connecte aussi aux deux serveurs au demarrage (voir logs
de la section 7.3) : c'est ce qui permet a l'agent IA de « voir » les 9 outils.

---

## 12. Partie 2 — Agent IA ebank-bot et chat REST

### 12.1 Configuration

- `EBankAIAgent` (`agents/EBankAIAgent.java`) :
  - injecte `ObjectProvider<ChatClient.Builder>` (auto-configure par `spring-ai-starter-model-openai`),
    `ChatMemory` (auto-configure : `MessageWindowChatMemory` + `InMemoryChatMemoryRepository`),
    `ObjectProvider<ToolCallbackProvider>` (outils MCP auto-configures par `spring-ai-starter-mcp-client`) ;
  - **system prompt** : assistant bancaire E-Bank repondant en francais, utilisant systematiquement
    les outils MCP, verifiant l'existence d'un client avant de creer un compte, demandant
    confirmation avant suppression ;
  - memoire de conversation : `MessageChatMemoryAdvisor` avec `ChatMemory.CONVERSATION_ID` ;
  - methodes `chat(String message)` et `chat(String message, String conversationId)`.
- Meme sans cle OpenAI, le bean est cree (non configure) : `chat(...)` leve
  `OpenAiNotConfiguredException` → HTTP 503 avec message explicite (mecanisme
  `OpenAiKeyEnvironmentPostProcessor` decrit dans `docs/architecture.md`).

### 12.2 Endpoints REST

| Methode | URL | Corps / parametres | Reponse |
|---|---|---|---|
| `POST` | `/api/chat` | `{"message":"...", "conversationId":"..."}` (`conversationId` optionnel) | `{"answer":"..."}` |
| `GET` | `/api/chat?message=...&conversationId=...` | `message` obligatoire, `conversationId` optionnel | `{"answer":"..."}` |

```powershell
# POST - question simple
curl.exe -s -X POST http://localhost:8083/api/chat `
  -H "Content-Type: application/json" `
  -d '{"message":"Quels sont les clients de la banque ?"}'

# POST - avec conversation (memoire)
curl.exe -s -X POST http://localhost:8083/api/chat `
  -H "Content-Type: application/json" `
  -d '{"message":"Donne-moi les comptes du client 1","conversationId":"conv-1"}'

# POST - question de suivi dans la meme conversation
curl.exe -s -X POST http://localhost:8083/api/chat `
  -H "Content-Type: application/json" `
  -d '{"message":"Et quel est le solde du premier compte ?","conversationId":"conv-1"}'

# GET
curl.exe -s "http://localhost:8083/api/chat?message=Quels%20sont%20les%20clients%20%3F"
```

Exemple de reponse :

```json
{"answer":"Voici les clients de la banque E-Bank : John Doe (john.doe@ebank.com), Jane Smith (jane.smith@ebank.com) et Rachid Alaoui (rachid.alaoui@ebank.com)."}
```

### 12.3 Scenarios de questions a tester

| Question | Outils MCP susceptibles d'etre appeles |
|---|---|
| « Quels sont les clients de la banque ? » | `listCustomers` |
| « Cherche les clients qui s'appellent Rachid » | `searchCustomers(keyword="Rachid")` |
| « Donne-moi les informations du client 1 » | `getCustomerById(id=1)` |
| « Cree un client nomme Alice Martin avec l'email alice@ebank.com » | `createCustomer` |
| « Quels sont les comptes du client 1 ? » | `getAccountsByCustomer(customerId=1)` |
| « Donne-moi les details du compte 1 » | `getAccountById(id=1)` (client enrichi via Feign) |
| « Cree un compte epargne de 5000 EUR pour le client 1 » | `getCustomerById(1)` puis `createAccount(5000, "EUR", "SAVINGS", 1)` |
| « Supprime le compte 5 » | `deleteAccount(id=5)` (apres confirmation) |

### 12.4 Gestion des erreurs

| Situation | Code HTTP | Reponse |
|---|---|---|
| Cle OpenAI absente | **503** | `{"status":503,"message":"La cle OpenAI n'est pas configuree. Definissez la variable d'environnement OPENAI_API_KEY ..."}` |
| Cle OpenAI invalide (401) | **500** | message contenant le detail de l'erreur OpenAI (`Incorrect API key provided ...`) |
| `message` vide / absent (POST) | **400** | `fieldErrors.message = "Le message est obligatoire"` |
| `message` absent (GET) | **400** | `"Le parametre 'message' est obligatoire"` |
| Serveur MCP indisponible | **500** | message d'erreur explicite (demarrer les microservices avant le bot) |

> Validation effectuee : sans cle, `POST/GET /api/chat` renvoie bien 503 avec le message clair ;
> avec une cle factice, le bot demarre, initialise l'agent avec les outils MCP, et renvoie une
> erreur 500 lisible contenant le 401 OpenAI.

---

## 13. Partie 2 — Bot Telegram

### 13.1 Creer le bot Telegram

1. Ouvrir Telegram et discuter avec **@BotFather**.
2. `/newbot` → choisir un nom (ex. `EBank Assistant`) puis un username unique terminant par `bot`
   (ex. `mon_ebank_bot`). BotFather renvoie un **token** du type `123456789:AA...`.
3. (Optionnel) `/setdescription` et `/setuserpic` pour personnaliser le bot.

### 13.2 Configurer et lancer

```powershell
$env:OPENAI_API_KEY      = "sk-..."
$env:TELEGRAM_BOT_ENABLED = "true"          # active telegram.bot.enabled=true
$env:TELEGRAM_BOT_NAME    = "mon_ebank_bot" # username sans @
$env:TELEGRAM_BOT_TOKEN   = "123456789:AA..."  # token BotFather

cd ebank-bot
mvn spring-boot:run
```

- Le bean `TelegramBot` (`@Component`, `@ConditionalOnProperty(name="telegram.bot.enabled", havingValue="true")`)
  etend `TelegramLongPollingBot`.
- Le starter `telegrambots-spring-boot-starter` 6.9.7.1 detecte automatiquement le bean
  `LongPollingBot` et l'enregistre aupres de l'API Telegram (`TelegramBotInitializer`).
- `onUpdateReceived` traite les messages texte : `/start` et `/help` renvoient un message
  d'accueil, sinon le bot appelle `EBankAIAgent.chat(message, "telegram-" + chatId)` (memoire par
  chat) et repond via `SendMessage` (tronque a 4096 caracteres). Les erreurs sont loguees et un
  message d'excuse est renvoye a l'utilisateur.
- Les messages non texte recoivent une reponse indiquant que seuls les messages texte sont traites.

### 13.3 Tester

1. Rechercher son bot dans Telegram et cliquer **Start** (ou `/start`).
2. Envoyer : « Quels sont les clients de la banque ? », « Donne-moi les comptes du client 1 »,
   « Cree un client Alice Martin alice@ebank.com ».
3. Le bot repond en francais apres avoir appele les outils MCP.

Remarque : si `TELEGRAM_BOT_TOKEN` est invalide, le demarrage echoue avec une erreur Telegram
explicite (le bot tente de s'enregistrer au demarrage). Sans `TELEGRAM_BOT_ENABLED=true`, aucun bot
Telegram n'est cree et l'application demarre normalement.

---

## 14. Partie 2 — Bot Discord

### 14.1 Creer le bot Discord

1. Aller sur le **Discord Developer Portal** : <https://discord.com/developers/applications> →
   **New Application** (nom : `EBank Bot`).
2. Onglet **Bot** → **Reset Token** → copier le token (`DISCORD_TOKEN`).
3. Toujours dans **Bot**, activer **Message Content Intent** (privileged gateway intent,
   necessaire pour lire le contenu des messages), puis **Save Changes**.
4. Onglet **OAuth2 → URL Generator** : cocher scope `bot`, permissions `View Channels`,
   `Send Messages`, `Read Message History` (valeur `68608`), puis ouvrir l'URL generee pour
   inviter le bot sur votre serveur (ou lui ecrire en message prive si `DIRECT_MESSAGES` est
   active).

### 14.2 Configurer et lancer

```powershell
$env:OPENAI_API_KEY     = "sk-..."
$env:DISCORD_BOT_ENABLED = "true"      # active discord.bot.enabled=true
$env:DISCORD_TOKEN       = "MTIz..."   # token du Developer Portal

cd ebank-bot
mvn spring-boot:run
```

- `DiscordBot` (`discord/DiscordBot.java`) est annote `@Component("ebankDiscordBot")`,
  `@DiscordController`, `@ConditionalOnProperty(name="discord.bot.enabled", havingValue="true")`.
  Sa methode `onMessageReceived(MessageReceivedEvent)` est annotee `@DiscordMapping` ; elle ignore
  les messages des bots, appelle `EBankAIAgent.chat(message, "discord-" + authorId)` et repond via
  `event.getChannel().sendMessage(response).queue()` (tronque a 2000 caracteres).
- Intents actives via `discord.gateway-intents=GUILD_MESSAGES,DIRECT_MESSAGES,MESSAGE_CONTENT`.

### 14.3 Particularite technique du starter Discord 5.0.4

Le starter `com.zgamelogic:spring-boot-starter-discord:5.0.4` declare dans
`META-INF/spring/...AutoConfiguration.imports` un bean `com.zgamelogic.discord.components.DiscordBot`
qui se connecte a Discord (JDA `build().awaitReady()`) **des le demarrage**, meme si le token est
vide. Pour que `ebank-bot` puisse demarrer sans Discord (mode par defaut, utile pour tester le chat
REST), ces classes d'auto-configuration sont **exclues** dans `EBankBotApplication` :

```java
@SpringBootApplication(exclude = {
        com.zgamelogic.discord.components.DiscordBot.class,
        com.zgamelogic.discord.components.DiscordListener.class,
        com.zgamelogic.discord.components.DiscordDispatcher.class,
        com.zgamelogic.discord.services.IronWood.class
})
```

Elles sont **re-importees conditionnellement** par `DiscordEnabledConfiguration` lorsque
`discord.bot.enabled=true` (`@ConditionalOnProperty`, `@EnableConfigurationProperties(DiscordBotProperties.class)`,
`@Import({...})`). On utilise donc bien les annotations du starter (`@DiscordController`,
`@DiscordMapping`, proprietes `discord.token`, `discord.gateway-intents`) tout en gardant un
demarrage propre sans token.

### 14.4 Tester

1. Ecrire dans un salon ou le bot a acces (ou en message prive) : « Quels sont les clients ? ».
2. Le bot repond dans le salon apres appel des outils MCP. Les logs `Message Discord recu de ...`
   confirment la reception.

---

## 15. Tests et builds Maven

Chaque module est un projet Maven **independant** (parent `spring-boot-starter-parent:3.4.5`,
Java 17). Aucun test n'appelle OpenAI, MCP, Eureka ou un conteneur : uniquement des tests
unitaires et slices (`@DataJpaTest`, `@WebMvcTest`, Mockito).

```powershell
# Pour chaque module : discovery-service, gateway-service, customer-service, ebank-service, ebank-bot
cd <module>
mvn -B -q -DskipTests package
mvn -B -q test
```

### Contenu des tests

| Module | Classes de test | Ce qui est verifie |
|---|---|---|
| `discovery-service` | `DiscoveryServiceApplicationTests` | Demarrage du contexte Eureka autonome (port aleatoire, aucun appel reseau) |
| `gateway-service` | `GatewayServiceApplicationTests` | Contexte Gateway sans Eureka + presence des routes statiques `customer-service` et `ebank-service` |
| `customer-service` | `CustomerRepositoryTest` (`@DataJpaTest`), `CustomerServiceTest` (Mockito), `CustomerRestControllerTest` (`@WebMvcTest` + `@MockitoBean`), `CustomerMcpToolsTest` | Persistance + recherche, logique metier, endpoints REST (200/201/204/400/404), enregistrement des 4 outils MCP |
| `ebank-service` | `EBankServiceTest` (Mockito), `EBankRestControllerTest` (`@WebMvcTest` + `@MockitoBean`), `BankAccountMcpToolsTest` | CRUD, enrichissement Feign, fallbacks `fallbackCustomer` / `fallbackCreateAccount` / `fallbackUpdateAccount`, 404/503, enregistrement des 5 outils MCP |
| `ebank-bot` | `ChatControllerTest` (`@WebMvcTest` + `@MockitoBean EBankAIAgent`), `EBankAIAgentTest` (Mockito) | `POST/GET /api/chat`, validation 400, 503 si cle OpenAI absente, construction du `ChatClient` avec memoire et outils MCP |

Resultats obtenus lors de la validation finale (2026-12-17) :

| Module | `mvn -B -q -DskipTests package` | `mvn -B -q test` |
|---|---|---|
| `discovery-service` | BUILD SUCCESS | BUILD SUCCESS |
| `gateway-service` | BUILD SUCCESS | BUILD SUCCESS |
| `customer-service` | BUILD SUCCESS | BUILD SUCCESS |
| `ebank-service` | BUILD SUCCESS | BUILD SUCCESS |
| `ebank-bot` | BUILD SUCCESS | BUILD SUCCESS |

Les rapports detailles sont generes dans `target/surefire-reports/` de chaque module.

---

## 16. Docker et Docker Compose

> Le daemon Docker n'etait pas demarre dans l'environnement de developpement : les Dockerfiles et
> `docker-compose.yml` sont fournis et prets a l'emploi, mais n'ont pas ete executes ici.

### Dockerfiles

Chaque module possede un `Dockerfile` base sur `eclipse-temurin:17-jre` qui copie le jar deja
construit (`target/<module>-0.0.1-SNAPSHOT.jar`) :

```dockerfile
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/customer-service-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### Construire les jars puis lancer Compose

```powershell
# 1. Construire les jars (obligatoire : les Dockerfiles copient target/*.jar)
foreach ($m in "discovery-service","gateway-service","customer-service","ebank-service","ebank-bot") {
    Push-Location $m; mvn -B -q -DskipTests package; Pop-Location
}

# 2. Partie 1 : discovery, customer-service, ebank-service, gateway-service
docker compose up --build -d
docker compose ps
curl.exe -s http://localhost:8080/api/customers

# 3. Partie 2 : ajouter ebank-bot (profil "ai")
$env:OPENAI_API_KEY = "sk-..."
docker compose --profile ai up --build -d
curl.exe -s -X POST http://localhost:8083/api/chat -H "Content-Type: application/json" -d '{"message":"Quels sont les clients ?"}'

# 4. Arret
docker compose --profile ai down
```

Points d'attention dans `docker-compose.yml` :

- `EUREKA_URL=http://discovery-service:8761/eureka/` pour les services conteneurises (nom de
  service Docker au lieu de `localhost`).
- `CUSTOMER_SERVICE_URL=http://customer-service:8081` et
  `EBANK_SERVICE_URL=http://ebank-service:8082` pour le client MCP de `ebank-bot`.
- `ebank-bot` est dans le profil `ai` (`docker compose --profile ai ...`), avec les variables
  `OPENAI_API_KEY`, `TELEGRAM_*`, `DISCORD_*` transmises depuis l'environnement de l'hote
  (ou un fichier `.env` non versionne — deja dans `.gitignore`).
- Demarrer `ebank-bot` apres que `customer-service` et `ebank-service` soient prets (le client MCP
  se connecte au demarrage) : en cas d'echec, relancer le conteneur
  (`docker compose --profile ai restart ebank-bot`).

---

## 17. Depannage

| Probleme | Cause probable | Solution |
|---|---|---|
| `Port 8761 was already in use` (ou 8080-8083) | Un autre service / projet utilise le port | Liberer le port ou surcharger `--server.port=9xxx` (et adapter `EUREKA_URL`, URLs MCP) |
| `ebank-bot` echoue au demarrage : `Connection refused` vers `/sse` | `customer-service` ou `ebank-service` pas encore demarre | Demarrer les microservices d'abord ; ou `--spring.ai.mcp.client.enabled=false` pour un test hors MCP |
| `/api/chat` renvoie 503 « La cle OpenAI n'est pas configuree » | `OPENAI_API_KEY` absent | `$env:OPENAI_API_KEY="sk-..."` puis redemarrer `ebank-bot` |
| `/api/chat` renvoie 500 avec `HTTP 401 ... Incorrect API key` | Cle OpenAI invalide/expiree | Regenerer une cle sur platform.openai.com |
| `/api/chat` renvoie 500 `Connection refused` | Serveur MCP arrete apres le demarrage du bot | Redemarrer les microservices puis `ebank-bot` |
| Gateway renvoie 503 `Unable to find instance for customer-service` | Service non enregistre dans Eureka (ou Eureka pas pret) | Attendre l'enregistrement (jusqu'a 30 s), verifier <http://localhost:8761> |
| `GET /api/accounts/1` renvoie « Service client indisponible (fallback) » | `customer-service` arrete ou circuit ouvert | Comportement normal du fallback ; redemarrer `customer-service`, attendre 15 s (HALF_OPEN) puis rappeler l'API |
| `ebank-bot` avec `DISCORD_BOT_ENABLED=true` echoue | Token Discord invalide ou intent `MESSAGE_CONTENT` non active | Verifier `DISCORD_TOKEN` et activer **Message Content Intent** dans le Developer Portal |
| `ebank-bot` avec `TELEGRAM_BOT_ENABLED=true` echoue | Token Telegram invalide | Verifier `TELEGRAM_BOT_TOKEN` / `TELEGRAM_BOT_NAME` (username sans `@`) |
| Swagger-UI vide / 404 | Service pas demarre ou chemin incorrect | Utiliser `/swagger-ui.html` (springdoc 2.8.6) |
| Les tests echouent avec `Port already in use` | Conflit de ports | Les tests slices n'ouvrent pas de port fixe ; `discovery-service` et `gateway-service` utilisent `RANDOM_PORT` |

---

## 18. Remarques et limites

- **Bases H2 en memoire** : les donnees sont perdues a chaque redemarrage (pratique pour un TP).
  En production, remplacer par PostgreSQL/MySQL (dependances deja prevues dans les conventions) et
  externaliser la configuration (Spring Cloud Config).
- **Spring AI 1.0.0** : le transport MCP disponible cote serveur WebMVC et cote client est **SSE**
  (`/sse` + `/mcp/message`). Le transport Streamable HTTP et la propriete
  `spring.ai.mcp.server.protocol` n'existent pas dans cette version (verifie dans les jars) ; ils
  sont apparus dans des versions ulterieures de Spring AI.
- **Absence de cle OpenAI** : Spring AI 1.0.0 exige une cle non vide pour creer `OpenAiChatModel`.
  Le projet contourne proprement ce comportement (`OpenAiKeyEnvironmentPostProcessor` +
  `ObjectProvider<ChatClient.Builder>`) pour que le bot demarre et renvoie un HTTP 503 lisible sur
  `/api/chat`.
- **Starter Discord 5.0.4** : ses classes d'auto-configuration sont exclues par defaut puis
  re-importees conditionnellement quand `discord.bot.enabled=true` (voir section 14.3).
- **Securite** : aucune cle n'est stockee dans le depot ; la cle OpenAI de l'enonce doit etre
  regeneree. Les APIs REST ne sont pas securisees (pas d'OAuth2/JWT) : hors perimetre de cet
  enonce, a ajouter en production (Keycloak / Spring Security OAuth2 Resource Server).
- **Tests** : uniquement unitaires/slices, sans OpenAI, MCP, Eureka ni Docker ; les validations
  d'integration (Eureka, Gateway, Feign, fallback Resilience4j, MCP SSE, demarrage du bot avec et
  sans cle) ont ete realisees manuellement en lancant les jars en local.
