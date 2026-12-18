# Architecture — Projet Systeme Distribue E-Bank

Ce document decrit l'architecture des deux parties du projet :

- **Partie 1** : socle microservices (Eureka, Gateway, Customer-Service, EBank-Service, OpenFeign, Resilience4j).
- **Partie 2** : agent IA Spring AI connecte aux microservices via **MCP** (Model Context Protocol), expose via REST, Telegram et Discord.

Les diagrammes PlantUML sources se trouvent dans [`docs/diagrams/`](diagrams/).

---

## 1. Vue d'ensemble (Partie 1 + Partie 2)

```mermaid
flowchart LR
    subgraph Canaux["Canaux utilisateur"]
        REST["REST /api/chat"]
        TG["Telegram"]
        DC["Discord"]
    end

    subgraph P2["Partie 2 - Agent IA"]
        BOT["ebank-bot :8083<br/>Spring AI ChatClient<br/>MCP client SSE<br/>TelegramBot / DiscordBot"]
        LLM["OpenAI API<br/>gpt-4o-mini"]
    end

    subgraph P1["Partie 1 - Microservices"]
        GW["gateway-service :8080<br/>Spring Cloud Gateway"]
        CS["customer-service :8081<br/>REST /api/customers<br/>MCP server SSE"]
        ES["ebank-service :8082<br/>REST /api/accounts<br/>MCP server SSE"]
        DISC["discovery-service :8761<br/>Eureka Server"]
        CSDB[("H2 customer-db")]
        ESDB[("H2 ebank-db")]
    end

    REST --> BOT
    TG --> BOT
    DC --> BOT
    BOT <-->|"Chat Completions + tool calls"| LLM
    BOT -->|"MCP SSE /sse"| CS
    BOT -->|"MCP SSE /sse"| ES

    GW -->|"/api/customers/** lb://customer-service"| CS
    GW -->|"/api/accounts/** lb://ebank-service"| ES
    ES -->|"OpenFeign + Resilience4j"| CS
    CS --> CSDB
    ES --> ESDB

    CS -.->|"enregistrement"| DISC
    ES -.->|"enregistrement"| DISC
    GW -.->|"decouverte"| DISC
```

### Ports

| Service | Port | Role |
|---|---|---|
| `discovery-service` | **8761** | Serveur Eureka (annuaire des microservices) |
| `gateway-service` | **8080** | Passerelle API (routes statiques + discovery locator + CORS) |
| `customer-service` | **8081** | Gestion des clients (REST + serveur MCP SSE) |
| `ebank-service` | **8082** | Gestion des comptes bancaires (REST + Feign + Resilience4j + serveur MCP SSE) |
| `ebank-bot` | **8083** | Agent IA Spring AI (REST + MCP client + Telegram + Discord) |

---

## 2. Partie 1 — Microservices

### 2.1 Decouverte (Eureka)

- `discovery-service` est un serveur Eureka autonome (`register-with-eureka=false`, `fetch-registry=false`).
- `customer-service`, `ebank-service` et `gateway-service` s'y enregistrent (`eureka.client.service-url.defaultZone=${EUREKA_URL:http://localhost:8761/eureka/}`).
- Console Eureka : <http://localhost:8761>.

### 2.2 Passerelle (Spring Cloud Gateway)

`gateway-service` (WebFlux, Spring Cloud Gateway 4.2.1) declare :

| Route | Predicat | URI cible | Filtre |
|---|---|---|---|
| `customer-service` | `Path=/api/customers/**` | `lb://customer-service` | aucun (le chemin `/api/customers` est conserve) |
| `ebank-service` | `Path=/api/accounts/**` | `lb://ebank-service` | aucun (le chemin `/api/accounts` est conserve) |

- `spring.cloud.gateway.discovery.locator.enabled=true` ajoute des routes dynamiques `/CUSTOMER-SERVICE/**` et `/EBANK-SERVICE/**` (en minuscules : `/customer-service/**`, `/ebank-service/**`).
- **CORS** global configure via `spring.cloud.gateway.globalcors.cors-configurations.[/**].*` (`allowed-origin-patterns=*`, méthodes GET/POST/PUT/DELETE/PATCH/OPTIONS, `allow-credentials=true`).
- SpringDoc WebFlux : <http://localhost:8080/swagger-ui.html>.

> Remarque : les microservices exposent directement `/api/customers` et `/api/accounts`. La gateway ne retire donc pas de prefixe (`StripPrefix` inutile), ce qui garantit que les memes URL fonctionnent en direct (8081/8082), via la gateway (8080), via Feign et dans Swagger/Postman.

### 2.3 Customer-Service

- Entite `Customer(id, name, email)` avec validation `@NotBlank` / `@Email`.
- Repository `CustomerRepository` (+ recherche `findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase`).
- Service `CustomerService` (DTO d'entree `CustomerRequestDTO`, DTO de sortie `CustomerResponseDTO`).
- REST `/api/customers` : `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`, `GET /search?keyword=`.
- `GlobalExceptionHandler` : 404 (client introuvable), 400 (validation), 500.
- Jeu de donnees initial (profil dev) : John Doe, Jane Smith, Rachid Alaoui (`app.seed.enabled=true`).
- H2 en memoire (`jdbc:h2:mem:customer-db`), console sur `/h2-console`.
- **Outils MCP** : `CustomerMcpTools` (`@Tool`) + `ToolCallbackProvider` (`MethodToolCallbackProvider`).

### 2.4 EBank-Service

- Entite `BankAccount(id, balance, createdAt, currency, type[CURRENT,SAVINGS], customerId, @Transient Customer customer)`.
- `CustomerRestClient` : `@FeignClient(name="customer-service", path="/api/customers")` → `GET /{id}`.
- `EBankService` :
  - `getAccountById(id)` : appele Feign puis enrichit le compte avec le client, protege par `@CircuitBreaker(name="customerService", fallbackMethod="fallbackCustomer")`.
  - `createAccount` / `updateAccount` : verifient que le client existe via Feign, proteges par le meme circuit (`fallbackCreateAccount`, `fallbackUpdateAccount`).
  - `listAccounts`, `getAccountsByCustomer`, `deleteAccount`.
- REST `/api/accounts` : `GET`, `GET /{id}`, `GET /by-customer/{customerId}`, `POST`, `PUT /{id}`, `DELETE /{id}`.
- **Outils MCP** : `BankAccountMcpTools` (`@Tool`) + `ToolCallbackProvider`.

### 2.5 Tolerance aux pannes (Resilience4j Circuit Breaker)

Annotations utilisees : `@CircuitBreaker` de `io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker`
(apportee par `spring-cloud-starter-circuitbreaker-resilience4j` → `resilience4j-spring-boot3` 2.2.0 + `spring-boot-starter-aop`).

Configuration (`ebank-service/src/main/resources/application.properties`) :

| Propriete | Valeur | Role |
|---|---|---|
| `sliding-window-type` | `COUNT_BASED` | fenetre sur les N derniers appels |
| `sliding-window-size` | `10` | taille de la fenetre glissante |
| `minimum-number-of-calls` | `5` | nombre minimum d'appels avant calcul du taux d'echec |
| `failure-rate-threshold` | `50` | ouverture du circuit a partir de 50 % d'echecs |
| `wait-duration-in-open-state` | `15s` | duree avant passage en HALF_OPEN |
| `permitted-number-of-calls-in-half-open-state` | `3` | appels test autorises en HALF_OPEN |
| `automatic-transition-from-open-to-half-open-enabled` | `true` | transition automatique OPEN → HALF_OPEN |
| `register-health-indicator` | `true` | indicateur de sante Actuator |

Comportement des fallbacks :

| Methode | Situation | Resultat |
|---|---|---|
| `getAccountById` | customer-service indisponible / circuit ouvert | `200` avec `customer = {id: customerId, name: "Service client indisponible (fallback)", email: "N/A"}` |
| `getAccountById` | compte inexistant | `404` (l'exception `AccountNotFoundException` est rejouee par le fallback) |
| `createAccount` / `updateAccount` | customer-service renvoie `404` | `404 CustomerNotFoundException` |
| `createAccount` / `updateAccount` | customer-service indisponible / circuit ouvert | `503 CustomerServiceUnavailableException` |

Actuator : `GET http://localhost:8082/actuator/health`, `/actuator/circuitbreakers`, `/actuator/metrics`.

```mermaid
sequenceDiagram
    participant C as Client
    participant E as ebank-service
    participant CB as CircuitBreaker customerService
    participant F as Feign CustomerRestClient
    participant CS as customer-service
    C->>E: GET /api/accounts/1
    E->>CB: getAccountById(1)
    CB->>F: getCustomerById(1)
    alt customer-service disponible
        F->>CS: GET /api/customers/1
        CS-->>F: 200 Customer
        F-->>E: Customer
        E-->>C: 200 compte + client
    else indisponible / circuit ouvert
        F--xCS: erreur connexion / timeout
        CB->>E: fallbackCustomer(1, ex)
        E-->>C: 200 compte + "Service client indisponible (fallback)"
    end
```

Diagramme detaille : [`docs/diagrams/sequence-resilience4j.puml`](diagrams/sequence-resilience4j.puml).

---

## 3. Partie 2 — Spring AI, MCP, Telegram, Discord

### 3.1 Serveurs MCP (Spring AI 1.0.0)

Spring AI 1.0.0 est utilise avec le BOM `org.springframework.ai:spring-ai-bom:1.0.0`.
Verification faite dans les jars locaux (`spring-ai-autoconfigure-mcp-server-1.0.0.jar`,
`spring-ai-autoconfigure-mcp-client-1.0.0.jar`, `spring-ai-model-1.0.0.jar`) :

- Annotations outils : `org.springframework.ai.tool.annotation.Tool`, `org.springframework.ai.tool.annotation.ToolParam`.
- Bean outils : `org.springframework.ai.tool.method.MethodToolCallbackProvider.builder().toolObjects(...).build()` retournant un `org.springframework.ai.tool.ToolCallbackProvider`.
- Serveur WebMVC (`spring-ai-starter-mcp-server-webmvc`) : dans la version **1.0.0**, le transport est **SSE** (`WebMvcSseServerTransportProvider`). Les proprietes reelles sont :
  - `spring.ai.mcp.server.name`, `spring.ai.mcp.server.version`, `spring.ai.mcp.server.type=sync`
  - `spring.ai.mcp.server.sse-endpoint=/sse`
  - `spring.ai.mcp.server.sse-message-endpoint=/mcp/message`
  - (il n'existe **pas** de propriete `spring.ai.mcp.server.protocol` en 1.0.0 ; le transport Streamable HTTP n'existe pas dans cette version).
- Le serveur MCP est donc expose sur :
  - `GET http://localhost:8081/sse` (flux SSE) et `POST http://localhost:8081/mcp/message` pour customer-service ;
  - `GET http://localhost:8082/sse` et `POST http://localhost:8082/mcp/message` pour ebank-service.

Outils exposes :

| Serveur | Outil MCP | Parametres | Description |
|---|---|---|---|
| customer-service | `listCustomers` | — | Liste tous les clients |
| customer-service | `getCustomerById` | `id` | Recupere un client par identifiant |
| customer-service | `searchCustomers` | `keyword` | Recherche par nom ou email |
| customer-service | `createCustomer` | `name`, `email` | Cree un client |
| ebank-service | `listAccounts` | — | Liste tous les comptes |
| ebank-service | `getAccountById` | `id` | Compte + client enrichi (via Feign + Circuit Breaker) |
| ebank-service | `getAccountsByCustomer` | `customerId` | Comptes d'un client |
| ebank-service | `createAccount` | `balance`, `currency`, `type` (`CURRENT`/`SAVINGS`), `customerId` | Cree un compte apres verification du client |
| ebank-service | `deleteAccount` | `id` | Supprime un compte |

### 3.2 Agent IA `ebank-bot`

- `EBankAIAgent` construit un `ChatClient` a partir du `ChatClient.Builder` auto-configure par
  `spring-ai-starter-model-openai` :
  - **system prompt** : assistant bancaire E-Bank repondant en francais et utilisant les outils MCP ;
  - **memoire** : `MessageChatMemoryAdvisor` + bean `ChatMemory` (auto-configure par Spring AI, `InMemoryChatMemoryRepository` + `MessageWindowChatMemory`) ; le `conversationId` est passe via `ChatMemory.CONVERSATION_ID` ;
  - **outils** : `defaultToolCallbacks(...)` avec le `ToolCallbackProvider` auto-configure par
    `spring-ai-starter-mcp-client` (`SyncMcpToolCallbackProvider`, active par
    `spring.ai.mcp.client.toolcallback.enabled=true`).
- Client MCP (Spring AI 1.0.0, transport **SSE** uniquement) :

```properties
spring.ai.mcp.client.name=ebank-bot-mcp-client
spring.ai.mcp.client.version=1.0.0
spring.ai.mcp.client.type=sync
spring.ai.mcp.client.request-timeout=30s
spring.ai.mcp.client.toolcallback.enabled=true
spring.ai.mcp.client.sse.connections.customerService.url=${CUSTOMER_SERVICE_URL:http://localhost:8081}
spring.ai.mcp.client.sse.connections.customerService.sse-endpoint=/sse
spring.ai.mcp.client.sse.connections.ebankService.url=${EBANK_SERVICE_URL:http://localhost:8082}
spring.ai.mcp.client.sse.connections.ebankService.sse-endpoint=/sse
```

- Modele OpenAI :

```properties
spring.ai.openai.api-key=${OPENAI_API_KEY:}
spring.ai.openai.chat.options.model=${OPENAI_MODEL:gpt-4o-mini}
spring.ai.openai.chat.options.temperature=0.3
```

- **Absence de cle OpenAI** : Spring AI 1.0.0 refuse de creer `OpenAiChatModel` si `api-key` est vide
  (`OpenAIAutoConfigurationUtil.resolveConnectionProperties` → `Assert.hasText`). Pour que le bot
  demarre quand meme et renvoie un message clair, `OpenAiKeyEnvironmentPostProcessor`
  (enregistre dans `META-INF/spring.factories`) desactive `spring.ai.model.chat`
  (`none`) et `spring.ai.chat.client.enabled` (`false`) lorsque la cle est absente.
  `EBankAIAgent` injecte alors `ObjectProvider<ChatClient.Builder>` (absent) et leve
  `OpenAiNotConfiguredException` → HTTP **503** avec message explicite sur `/api/chat`.
- Les autoconfigurations OpenAI inutiles (embeddings, images, moderation, audio) sont desactivees
  (`spring.ai.model.*=none`).

### 3.3 Canaux Telegram et Discord

- **Telegram** (`telegram/TelegramBot.java`) : etend `TelegramLongPollingBot`, bean conditionnel
  `@ConditionalOnProperty(name="telegram.bot.enabled", havingValue="true")`. Le starter
  `org.telegram:telegrambots-spring-boot-starter:6.9.7.1` enregistre automatiquement le bean
  `LongPollingBot` aupres de l'API Telegram via `TelegramBotInitializer`.
- **Discord** (`discord/DiscordBot.java`) : annote `@Component("ebankDiscordBot")`,
  `@DiscordController`, `@ConditionalOnProperty(name="discord.bot.enabled", havingValue="true")`,
  methode `@DiscordMapping` sur `MessageReceivedEvent` (starter `com.zgamelogic:spring-boot-starter-discord:5.0.4`).
  Le starter fournit `DiscordBotProperties(discord.token, discord.gateway-intents, ...)`.
  **Particularite** : le bean `com.zgamelogic.discord.components.DiscordBot` du starter se connecte
  a Discord (JDA `build().awaitReady()`) des le demarrage, meme sans token. Ses classes
  d'autoconfiguration sont donc exclues dans `@SpringBootApplication(exclude=...)` et
  re-importees conditionnellement par `DiscordEnabledConfiguration` quand `discord.bot.enabled=true`.
  Ainsi le bot demarre sans token Discord quand l'option est desactivee (valeur par defaut).

```mermaid
sequenceDiagram
    participant U as Utilisateur (REST / Telegram / Discord)
    participant B as ebank-bot (EBankAIAgent)
    participant O as OpenAI API
    participant M as Client MCP SSE
    participant ES as ebank-service (MCP)
    participant CS as customer-service (MCP)
    U->>B: question
    B->>O: Chat Completion (system prompt + 9 outils MCP + memoire)
    O-->>B: tool_calls getCustomerById / getAccountsByCustomer ...
    B->>M: appel outil MCP
    alt outil client
        M->>CS: POST /mcp/message (tools/call)
        CS-->>M: resultat JSON
    else outil compte
        M->>ES: POST /mcp/message (tools/call)
        ES-->>M: resultat JSON
    end
    M-->>B: ToolResponse
    B->>O: resultat outil
    O-->>B: reponse finale en francais
    B-->>U: reponse
```

Diagramme detaille : [`docs/diagrams/sequence-chat-mcp.puml`](diagrams/sequence-chat-mcp.puml).

### 3.4 Diagrammes PlantUML disponibles

| Fichier | Contenu |
|---|---|
| `docs/diagrams/architecture-partie1.puml` | Architecture composants Partie 1 |
| `docs/diagrams/architecture-partie2.puml` | Architecture composants Partie 2 (agent IA, MCP, bots) |
| `docs/diagrams/class-diagram.puml` | Diagramme de classes (entites, DTO, services, controleurs, outils MCP, agent) |
| `docs/diagrams/sequence-resilience4j.puml` | Sequence Resilience4j (nominal, fallback, circuit ouvert, retour a la normale) |
| `docs/diagrams/sequence-chat-mcp.puml` | Sequence chatbot → OpenAI → MCP → microservices |

Ils peuvent etre visualises avec l'extension PlantUML de VS Code ou <https://www.plantuml.com/plantuml/>.
