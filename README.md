# ebank-micro-services-app

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4%20%2F%204.x-6DB33F?logo=springboot&logoColor=white)
![Angular](https://img.shields.io/badge/Angular-21-DD0031?logo=angular&logoColor=white)
![Kafka](https://img.shields.io/badge/Apache%20Kafka-4.1-231F20?logo=apachekafka&logoColor=white)
![Keycloak](https://img.shields.io/badge/Keycloak-26-4D4D4D?logo=keycloak&logoColor=white)

A digital banking system built with microservices. Clients request a credit from an Angular web application or from a Telegram bot, and advisors accept or reject it. Apache Kafka carries the events that become client notifications, and Keycloak secures access.

## Contents
- [Overview](#overview)
- [Features](#features)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [How it works](#how-it-works)
- [Services](#services)
- [Data model](#data-model)
- [Security](#security)
- [API reference](#api-reference)
- [Kafka and reliability](#kafka-and-reliability)
- [Project structure](#project-structure)
- [Getting started](#getting-started)
- [Demo accounts](#demo-accounts)
- [Test scenarios](#test-scenarios)
- [Automated tests](#automated-tests)
- [Screenshots](#screenshots)
- [Known limitations](#known-limitations)
- [Contributing](#contributing)
- [License](#license)

## Overview
The project models one banking process from start to finish: **a client asks for a credit, an advisor decides, and the client is informed**.

| Actor | What they can do |
| :--- | :--- |
| **Client** | See their accounts, submit credit requests (web or Telegram), follow their status, read notifications, link Telegram |
| **Advisor** | See all accounts, review credit requests, filter them by period, accept or reject with a reason, read statistics |

## Features
- **Two submission channels:** an Angular form, and a guided Telegram conversation that submits through MCP (Model Context Protocol) only after the client types `CONFIRM`.
- **Advisor dashboard:** total, pending, accepted, rejected and processed counts, average processing time, filters by submission and decision period.
- **Notifications:** credit events are stored in an outbox, published to Kafka and saved once each, even if delivered twice.
- **Security:** OpenID Connect login, JWT-protected APIs, `CLIENT` and `ADVISOR` roles, and ownership checks on client data.
- **Telegram status:** `/status` lists the client's own requests.
- **AI assistant:** web, Telegram and Discord chat (Google Gemini) for general banking questions. It has no tools, so it cannot read or change bank data.

## Tech stack
| Layer | Technologies |
| :--- | :--- |
| Language | Java 21, TypeScript 5.9 |
| Back end | Spring Boot (`credit-service` 4.2.0, `ebank-bot` 3.4.1, other services 4.1.1), Spring Cloud Gateway, Netflix Eureka, OpenFeign |
| AI and tools | Spring AI, Google Gemini, MCP server (`credit-service`), MCP client (`ebank-bot`) |
| Messaging | Apache Kafka 4.1.1 (KRaft mode, no ZooKeeper) |
| Security | Keycloak 26.3.3, OAuth 2.0 resource servers |
| Persistence | Spring Data JPA, H2 |
| Front end | Angular 21, Bootstrap 5, keycloak-angular, ngx-markdown |
| Bots | TelegramBots 8.3.0 (long polling), JDA 5.6.1 (Discord) |

## Architecture
```mermaid
flowchart LR
  subgraph Clients
    A[Angular app]
    T[Telegram]
    DS[Discord]
  end

  K[Keycloak]
  G[API Gateway :9999]

  subgraph Services
    C[credit-service]
    E[ebank-service]
    U[customer-service]
    N[notification-service]
    B[ebank-bot]
  end

  Q[[Kafka: credit-events]]

  A -->|login, PKCE| K
  A -->|JWT| G
  G --> C
  G --> E
  G --> U
  G --> N
  G --> B
  T <--> B
  DS <--> B
  B -->|MCP + internal token| C
  B -->|account linking| U
  C -->|resolve chat id| U
  E -->|Feign + internal token| U
  C -->|outbox publisher| Q
  Q --> N
```

**Design choices**

| Choice | Why |
| :--- | :--- |
| One database per service | Each service owns its data; others ask through its API |
| Service discovery (Eureka) | The gateway builds its routes from registered services, as `/SERVICE-NAME/**` |
| Events for notifications | A decision does not wait for, or fail with, `notification-service` |
| Transactional outbox | A request and its event are saved together, so a Kafka outage does not lose the event |
| Deterministic Telegram flow | Credit requests are collected by plain code, not by the AI model |

## How it works

### Credit request lifecycle
```mermaid
stateDiagram-v2
  [*] --> PENDING: client submits
  PENDING --> ACCEPTED: advisor accepts (reason required)
  PENDING --> REJECTED: advisor rejects (reason required)
  ACCEPTED --> [*]
  REJECTED --> [*]
```
A decision is final. Trying to decide an already processed request returns `409 Conflict`.

### From submission to notification
```mermaid
sequenceDiagram
  actor Client
  participant C as credit-service
  participant DB as Credit DB
  participant K as Kafka
  participant N as notification-service
  actor Advisor

  Client->>C: submit request
  C->>DB: save request + outbox event (one transaction)
  DB-->>C: committed
  C-->>Client: reference CR-...
  C->>K: publish pending events (every 5 s)
  K->>N: CREDIT_REQUEST_SUBMITTED
  N->>N: save notification
  Advisor->>C: accept or reject with reason
  C->>DB: update status + outbox event
  C->>K: publish
  K->>N: CREDIT_REQUEST_ACCEPTED or REJECTED
  N->>N: save notification
```
Notifications appear in the web application.

### Telegram account linking
1. The signed-in client opens **Telegram** in Angular and generates an 8-digit code.
2. The client sends `/link CODE` to the bot in a private chat.
3. `customer-service` checks the code and stores the chat ID on the customer.

The code is valid for 5 minutes, works once, and is stored only as a SHA-256 hash.

### Telegram credit request
| Client sends | Bot does |
| :--- | :--- |
| `/credit` | Asks for the amount |
| an amount | Asks for the duration in months |
| a duration | Shows a summary |
| `CONFIRM` | Calls the MCP tool and returns the reference |
| `/cancel` | Drops the draft; nothing is created |
| `/status` | Lists the client's own requests |

- The customer is always found from the linked chat ID, never from the message text.
- Each draft has a submission ID, so retrying `CONFIRM` does not create a duplicate.
- A draft expires after 10 minutes without progress.

## Services
| Component | Port | Role | Storage |
| :--- | :--- | :--- | :--- |
| `discovery-service` | 8761 | Eureka registry | none |
| `gateway-service` | 9999 | Single API entry point for the web app | none |
| `customer-service` | 8056 | Customers and Telegram linking | H2 in memory |
| `ebank-service` | 8057 | Bank accounts | H2 in memory |
| `credit-service` | 8058 | Credit requests, statistics, MCP tools, outbox | H2 file |
| `notification-service` | 8059 | Kafka consumer and notifications | H2 file |
| `ebank-bot` | 8060 | Telegram, Discord and web assistant | in-memory drafts |
| `angular-front` | 4200 | Web application | none |
| Keycloak | 8080 | Identity provider | Docker volume |
| Kafka | 9092 | Event broker | Docker volume |

On startup, `customer-service` creates three customers and `ebank-service` creates five accounts for each, with random types and balances.

### Web pages
| Route | Page | Access |
| :--- | :--- | :--- |
| `/accounts` | Own accounts (client) or all accounts (advisor) | signed in |
| `/bot` | AI assistant | signed in |
| `/credit/request` | New credit request | `CLIENT` |
| `/credit/my` | My credit requests | `CLIENT` |
| `/notifications` | Notification history | `CLIENT` |
| `/telegram` | Link Telegram | `CLIENT` |
| `/advisor/credits` | Credit management | `ADVISOR` |

## Data model
| Entity | Service | Main fields |
| :--- | :--- | :--- |
| `Customer` | customer | `id`, `name`, `email`, `telegramChatId` |
| `TelegramLinkCode` | customer | `codeHash`, `customerId`, `expiresAt`, `used` |
| `BankAccount` | ebank | `id`, `type`, `balance`, `createdAt`, `customerId` |
| `CreditRequest` | credit | `reference`, `clientId`, `amount`, `durationMonths`, `status`, `createdAt`, `decidedAt`, `advisorId`, `decisionReason` |
| `OutboxEvent` | credit | `eventId`, `eventType`, `payload`, `status`, `attempts`, `lastError` |
| `Notification` | notification | `eventId`, `reference`, `clientId`, `eventType`, `title`, `message`, `createdAt` |

## Security
- **Login:** Angular uses the public Keycloak client `ebank-angular` in realm `ebank-realm`, with PKCE.
- **APIs:** `customer`, `ebank`, `credit` and `notification` services validate the JWT and read roles from `realm_access.roles`.
- **Client identity:** the `clientId` claim in the token decides whose data is returned. A client asking for someone else's credit request, account or notification by ID gets `404`.
- **Advisor identity:** recorded from the token's `preferred_username`.
- **Service-to-service calls:** internal and MCP endpoints require the `X-Internal-Token` header.

## API reference
Through the gateway, prefix each path with the service name, for example `http://localhost:9999/CREDIT-SERVICE/api/credits/my`.

### credit-service
| Method | Path | Access | Purpose |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/credits` | `CLIENT` | Submit a request |
| `GET` | `/api/credits/my` | `CLIENT` | Own requests |
| `GET` | `/api/credits` | `ADVISOR` | All requests |
| `GET` | `/api/credits/{reference}` | owner or `ADVISOR` | One request |
| `GET` | `/api/credits/status/{status}` | `ADVISOR` | By status |
| `GET` | `/api/credits/advisor/requests` | `ADVISOR` | Filter by period |
| `GET` | `/api/credits/advisor/statistics` | `ADVISOR` | Counts and average processing time |
| `PUT` | `/api/credits/{reference}/accept` | `ADVISOR` | Accept with a reason |
| `PUT` | `/api/credits/{reference}/reject` | `ADVISOR` | Reject with a reason |
| `POST` | `/internal/telegram/credits` | internal token | Submit for a linked chat |

Filter parameters (ISO date-time): `submissionStart`, `submissionEnd`, `decisionStart`, `decisionEnd`.

Example request body:
```json
{ "amount": 10000, "durationMonths": 12 }
```
Decision body:
```json
{ "reason": "Request meets all eligibility criteria" }
```

**MCP tools** (endpoint `/mcp`, internal token): `submitCreditRequest`, `getMyCreditStatus`.

### customer-service
| Method | Path | Access |
| :--- | :--- | :--- |
| `GET` | `/customers` | `ADVISOR` |
| `GET` | `/customers/{id}` | owner or `ADVISOR` |
| `POST` | `/telegram/link-code` | signed-in client |
| `POST` | `/internal/telegram/link` | internal token |
| `GET` | `/internal/telegram/customer?chatId=` | internal token |
| `GET` | `/internal/customers/{id}` | internal token |

### ebank-service
| Method | Path | Access |
| :--- | :--- | :--- |
| `GET` | `/accounts` | `ADVISOR` |
| `GET` | `/accounts/my` | `CLIENT` |
| `GET` | `/accounts/{id}` | owner or `ADVISOR` |

### notification-service
| Method | Path | Access |
| :--- | :--- | :--- |
| `GET` | `/api/notifications` | `ADVISOR` |
| `GET` | `/api/notifications/{id}` | owner or `ADVISOR` |
| `GET` | `/api/notifications/client/{clientId}` | `CLIENT` (returns the caller's own) |
| `GET` | `/api/notifications/client/{clientId}/count` | `CLIENT` (counts the caller's own) |

### ebank-bot
| Method | Path | Purpose |
| :--- | :--- | :--- |
| `GET` | `/chat?query=` | Full answer |
| `GET` | `/chatStream?query=` | Streamed answer |

`POST /customers` and `POST /accounts` require an `ADMIN` role, which the imported realm does not define.

### Swagger UI
| Service | URL | Note |
| :--- | :--- | :--- |
| `notification-service` | http://localhost:8059/swagger-ui.html | Page is public; use **Authorize** with a token to call the APIs |
| `ebank-bot` | http://localhost:8060/swagger-ui.html | No authentication |

The other services include Swagger libraries in some cases, but their security rules block the page without a token.

## Kafka and reliability
| Setting | Value |
| :--- | :--- |
| Broker | `localhost:9092` |
| Topic | `credit-events`, keyed by request reference |
| Consumer group | `notification-service-group` |
| Dead-letter topic | `credit-events.DLT` |
| Event types | `CREDIT_REQUEST_SUBMITTED`, `CREDIT_REQUEST_ACCEPTED`, `CREDIT_REQUEST_REJECTED` |

Each event carries `eventId`, `eventType`, `reference`, `clientId`, `amount`, `durationMonths`, `status`, `occurredAt`, `advisorId` and `decisionReason`.

- **Outbox:** pending events are published every 5 seconds, up to 50 at a time. A failed send stays pending and is retried.
- **No duplicates:** `notification-service` ignores an `eventId` it has already saved.
- **Errors:** a failed message is retried 3 times, 1 second apart, then sent to the dead-letter topic. Invalid events go there directly.

## Project structure
```text
ebank-micro-services-app/
├── angular-front/          Web application
├── discovery-service/      Eureka server
├── gateway-service/        API gateway
├── customer-service/       Customers, Telegram linking
├── ebank-service/          Bank accounts
├── credit-service/         Credit workflow, MCP tools, outbox
├── notification-service/   Kafka consumer, notifications
├── ebank-bot/              Telegram, Discord, web assistant
├── keycloak/               Realm imported at first start
├── docs/                   Credit flow notes and screenshots
└── docker-compose.yml      Keycloak and Kafka
```

## Getting started

### Prerequisites
JDK 21, Maven 3.8+, Node.js with npm, and Docker.

You also need a Google AI API key, a Telegram bot token and a Discord bot token to run `ebank-bot`. Enable the **Message Content** intent for the Discord bot.

### Environment variables
| Variable | Used by |
| :--- | :--- |
| `INTERNAL_SERVICE_TOKEN` (same long random value everywhere) | customer, ebank, credit, bot |
| `GOOGLE_API_KEY` | bot |
| `TELEGRAM_BOT_TOKEN` | bot |
| `DISCORD_BOT_TOKEN` | bot |
| `CUSTOMER_SERVICE_URL` (optional, default `http://localhost:8056`) | credit |

Never commit these values.

PowerShell:
```powershell
$env:INTERNAL_SERVICE_TOKEN = "<long-random-value>"
```
Bash:
```bash
export INTERNAL_SERVICE_TOKEN="<long-random-value>"
```

### 1. Start Keycloak and Kafka
```bash
docker compose up -d
```
The realm in `keycloak/` is imported on first start. An existing `ebank-realm` is not overwritten. `docker compose down -v` forces a new import but **erases Keycloak and Kafka data**.

### 2. Start the back end
Run each service in its own terminal, in this order: discovery, gateway, customer, ebank, credit, notification, bot.
```bash
cd discovery-service   # then each of the other services
mvn spring-boot:run
```
Check http://localhost:8761 to confirm the services are registered.

### 3. Start the front end
```bash
cd angular-front
npm ci
npm start
```
Open http://localhost:4200.

## Demo accounts
For local demonstration only.

| Username | Password | Role | Customer ID |
| :--- | :--- | :--- | :--- |
| `client1` | `demo123` | `CLIENT` | 1 |
| `client2` | `demo123` | `CLIENT` | 2 |
| `advisor1` | `demo123` | `ADVISOR` | none |

Customer data is held in memory, so link Telegram again after restarting `customer-service`.

## Test scenarios
| # | Steps | Expected result |
| :--- | :--- | :--- |
| 1 | As `client1`, submit a request in Angular | A reference `CR-...` is shown |
| 2 | Link Telegram, then `/credit`, amount, duration, `CONFIRM` | The bot returns a reference |
| 3 | Open **My Credit Requests** and the advisor's **Credit Management** | Both requests appear |
| 4 | Decide the Telegram request | Dashboard, client status and notification update |
| 5 | `/credit`, then `/cancel` | No request is created |
| 6 | As `client2`, read `client1`'s request | `404` |
| 7 | As a client, call the advisor API | `403` |
| 8 | Stop `notification-service`, decide a request, restart it | The notification arrives |
| 9 | Replay an event with the same `eventId` | No duplicate appears |
| 10 | Send `/status` | Your requests are listed |

## Automated tests
From the project root (PowerShell):
```powershell
$env:INTERNAL_SERVICE_TOKEN = "test-value"
foreach ($s in "discovery-service","gateway-service","customer-service","ebank-service","credit-service","notification-service","ebank-bot") {
  mvn -f "$s/pom.xml" clean test
  if ($LASTEXITCODE) { Write-Host "FAILED: $s"; break }
}
```
Front end:
```bash
cd angular-front
npm test
```

## Screenshots

### Client workflow

**Submitting a credit request.** The form confirms the submission and shows the reference.

![Submitting a credit request](docs/images/client-credit-request-submission.png)

**Requests awaiting review.** All new requests start as `PENDING`.

![Requests awaiting review](docs/images/client-credit-requests-pending.png)

**Requests with decisions.** Accepted and rejected requests show the date and reason.

![Requests with decisions](docs/images/client-credit-requests-decisions.png)

**Notification history.** One entry per submission and decision.

![Notification history](docs/images/notifications-history.png)

**Client accounts.** A client sees only their own accounts.

![Client accounts](docs/images/client-accounts-overview.png)

### Advisor workflow

**Credit management dashboard.** Statistics, period filters and accept or reject actions.

![Credit management dashboard](docs/images/advisor-credit-management.png)

**All accounts.** An advisor sees the accounts of every customer.

![All accounts](docs/images/accounts-records-overview.png)

### Service discovery and monitoring

**Eureka registry with all services**

![Eureka registry with all services](docs/images/eureka-service-registry.png)

**Notification Service health check** (`/actuator/health`)

![Notification Service health check](docs/images/notification-service-runtime.png)

### Notification API (Swagger)
The request examples below were captured without a token. The current code requires one.

**Endpoints**

![Notification Service endpoints](docs/images/notification-service-swagger.png)

**List all**

![List all notifications](docs/images/credit-service-swagger-01.png)

**Get by ID**

![Get a notification by ID](docs/images/credit-service-swagger-02.png)

**By client**

![Notifications by client](docs/images/credit-service-swagger-03.png)

**Count by client**

![Notification count by client](docs/images/credit-service-swagger-04.png)

### Keycloak configuration

**Realms**

![Realms](docs/images/keycloak-realms.png)

**Angular client**

![Angular client](docs/images/keycloak-angular-client.png)

**Client scopes of the Angular client**

![Client scopes of the Angular client](docs/images/kafka-topics-and-events.png)

**Users**

![Users](docs/images/keycloak-users.png)

**Realm roles**

![Realm roles](docs/images/keycloak-realm-roles.png)

### Project tree in the IDE

![Project tree in the IDE](docs/images/project-structure.png)

### Earlier version (October 2026)
These show the project before the credit workflow and its security. The bot can no longer list customers or accounts.

**Eureka dashboard**

<img width="1873" height="286" alt="Eureka dashboard" src="https://github.com/user-attachments/assets/0c927c76-4d12-4ae4-a786-f4b4a10534e9" />

**Customers through the API Gateway**

<img width="565" height="547" alt="Customers through the API Gateway" src="https://github.com/user-attachments/assets/f43cb17c-efa5-4ea5-9a96-14452b5a49ff" />

**Accounts through the API Gateway**

<img width="592" height="1027" alt="Accounts through the API Gateway" src="https://github.com/user-attachments/assets/3907a388-5578-469a-a10b-d78b523e4398" />

**Swagger UI: customer API**

<img width="1853" height="330" alt="Swagger UI for the customer API" src="https://github.com/user-attachments/assets/0890c242-0768-4e24-8bd9-2e50ee4de04f" />

**Swagger UI: account API**

<img width="1816" height="306" alt="Swagger UI for the account API" src="https://github.com/user-attachments/assets/eee1ae3e-02d9-45a6-88b2-a18a44913d2d" />

**Swagger UI: chatbot API**

<img width="1827" height="927" alt="Swagger UI for the chatbot API" src="https://github.com/user-attachments/assets/0e0a4b65-3e9d-4711-9add-b70a284eb6b5" />

**Discord: accounts of a customer**

<img width="1362" height="773" alt="Discord showing the accounts of a customer" src="https://github.com/user-attachments/assets/c8175a32-b3ce-42e1-9d05-991566a9dbf7" />

**Discord: list of customers**

<img width="405" height="235" alt="Discord showing the list of customers" src="https://github.com/user-attachments/assets/9ff26bbd-8c54-4f73-8930-3082655b55ad" />

**Angular accounts list**

<img width="1915" height="961" alt="Angular accounts list" src="https://github.com/user-attachments/assets/873513ac-8771-42f1-b276-2e27ae8dd019" />

## Known limitations
This is a local demonstration setup, not a production deployment.

- `ebank-bot` chat endpoints have no authentication.
- The gateway allows requests from any origin.
- Keycloak runs in development mode with the `admin` / `admin` account.
- Customers and accounts are lost on restart.
- Service URLs are written for `localhost`.

## Contributing
1. Fork the repository and create a feature branch.
2. Commit and push your changes.
3. Open a pull request against `main`.

## License
This project is currently unlicensed. Contact the repository owner about use, distribution and contributions.
