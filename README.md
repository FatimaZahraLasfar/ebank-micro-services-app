# ebank-micro-services-app

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4%20%2F%204.x-6DB33F?logo=springboot&logoColor=white)
![Angular](https://img.shields.io/badge/Angular-21-DD0031?logo=angular&logoColor=white)
![Kafka](https://img.shields.io/badge/Apache%20Kafka-4.1-231F20?logo=apachekafka&logoColor=white)
![Keycloak](https://img.shields.io/badge/Keycloak-26-4D4D4D?logo=keycloak&logoColor=white)

A digital banking system built with microservices. Clients request a credit from the Angular application or from a Telegram bot, and advisors accept or reject it. Kafka carries the events that become client notifications, and Keycloak secures access.

## Contents
- [Features](#features)
- [Architecture](#architecture)
- [Services](#services)
- [Getting started](#getting-started)
- [Demo accounts](#demo-accounts)
- [Kafka](#kafka)
- [Test scenarios](#test-scenarios)
- [Automated tests](#automated-tests)
- [Screenshots](#screenshots)
- [Contributing](#contributing)
- [License](#license)

## Features
- **Two deposit channels:** an Angular form, and a Telegram conversation that submits through MCP only after an explicit `CONFIRM`.
- **Advisor dashboard:** pending, accepted and rejected counts, average decision time, period filters, and decisions with a reason.
- **Notifications:** credit events are stored in an outbox, published to Kafka and consumed without duplicates.
- **Security:** OpenID Connect login, OAuth 2.0 protected APIs, `CLIENT` and `ADVISOR` roles.
- **Extension:** `/status` in Telegram lists the client's own requests.
- **Assistant:** web, Telegram and Discord chat for general banking questions. It has no access to customer or account data.

## Architecture
```mermaid
flowchart LR
  A[Angular] -->|OpenID Connect| K[Keycloak]
  A -->|JWT| G[API Gateway]
  G --> C[credit-service]
  G --> E[ebank-service]
  G --> U[customer-service]
  G --> N[notification-service]
  T[Telegram] --> B[ebank-bot]
  B -->|MCP + internal token| C
  B -->|account linking| U
  C -->|resolve chat id| U
  C --> D[(credit DB + outbox)]
  D --> Q[[Kafka: credit-events]]
  Q --> N
```
All services register with Eureka (`discovery-service`).

**Telegram deposit:** the client generates a code in Angular, sends `/link CODE` to the bot, then uses `/credit`. `credit-service` finds the customer from the linked chat ID, never from the message text.

## Services
| Component | Port | Role |
| :--- | :--- | :--- |
| `discovery-service` | 8761 | Eureka registry |
| `gateway-service` | 9999 | Single API entry point |
| `customer-service` | 8056 | Customers and Telegram linking |
| `ebank-service` | 8057 | Bank accounts |
| `credit-service` | 8058 | Credit requests, statistics, MCP tools, outbox |
| `notification-service` | 8059 | Kafka consumer and notifications |
| `ebank-bot` | 8060 | Telegram, Discord and web assistant |
| `angular-front` | 4200 | Web application |
| Keycloak | 8080 | Identity provider |
| Kafka | 9092 | Event broker |

## Getting started
### Prerequisites
JDK 21, Maven 3.8+, Node.js with npm, and Docker.

### Environment variables
| Variable | Used by |
| :--- | :--- |
| `INTERNAL_SERVICE_TOKEN` (same long random value everywhere) | customer, credit, bot |
| `GOOGLE_API_KEY` | bot |
| `TELEGRAM_BOT_TOKEN` | bot |
| `DISCORD_BOT_TOKEN` | bot |
| `CUSTOMER_SERVICE_URL` (optional, default `http://localhost:8056`) | credit or bot |

Never commit these values.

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

### 3. Start the front end
```bash
cd angular-front
npm ci
npm start
```
Open http://localhost:4200.

Swagger UI is at `/swagger-ui.html` on the services that provide it, for example `http://localhost:8058/swagger-ui.html`.

## Demo accounts
For local demonstration only.

| Username | Password | Role | Customer ID |
| :--- | :--- | :--- | :--- |
| `client1` | `demo123` | `CLIENT` | 1 |
| `client2` | `demo123` | `CLIENT` | 2 |
| `advisor1` | `demo123` | `ADVISOR` | none |

Customer data is held in memory, so link Telegram again after restarting `customer-service`.

## Kafka
- Broker: `localhost:9092`
- Topic: `credit-events`, keyed by request reference
- Dead-letter topic: `credit-events.DLT`
- Each event has a unique `eventId`, used to ignore duplicates

## Test scenarios
1. As `client1`, submit a request in Angular.
2. Link Telegram, then send `/credit`, an amount, a duration and `CONFIRM`.
3. Check that both requests appear in **My Credit Requests** and in the advisor's **Credit Management**.
4. Decide the Telegram request, then check the dashboard, the client's status and the notification.
5. Send `/credit` followed by `/cancel`: no request is created.
6. As `client2`, try to read `client1`'s request. As a client, try the advisor API. Both must be refused.
7. Stop `notification-service`, decide a request and restart it: the notification arrives.
8. Replay an event with the same `eventId`: no duplicate appears.
9. Send `/status` to list your requests.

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

**Submitting a credit request**

![Submitting a credit request](docs/images/client-credit-request-submission.png)

**Requests awaiting review**

![Requests awaiting review](docs/images/client-credit-requests-pending.png)

**Requests with decisions**

![Requests with decisions](docs/images/client-credit-requests-decisions.png)

**Notification history**

![Notification history](docs/images/notifications-history.png)

**Client accounts**

![Client accounts](docs/images/client-accounts-overview.png)

### Advisor workflow

**Credit management dashboard**

![Credit management dashboard](docs/images/advisor-credit-management.png)

**All accounts**

![All accounts](docs/images/accounts-records-overview.png)

### API documentation and monitoring

**Notification Service: endpoints**

![Notification Service: endpoints](docs/images/notification-service-swagger.png)

**Notification Service: list all**

![Notification Service: list all](docs/images/credit-service-swagger-01.png)

**Notification Service: get by ID**

![Notification Service: get by ID](docs/images/credit-service-swagger-02.png)

**Notification Service: by client**

![Notification Service: by client](docs/images/credit-service-swagger-03.png)

**Notification Service: count by client**

![Notification Service: count by client](docs/images/credit-service-swagger-04.png)

**Notification Service: health check**

![Notification Service: health check](docs/images/notification-service-runtime.png)

**Eureka registry with all services**

![Eureka registry with all services](docs/images/eureka-service-registry.png)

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

### Project structure

**Project tree in the IDE**

![Project tree in the IDE](docs/images/project-structure.png)

### Earlier version (October 2026)
These show the project before the credit workflow and its security. The bot can no longer list customers or accounts.

**Eureka dashboard**

<img width="1873" height="286" alt="Screenshot 2026-10-12 141002" src="https://github.com/user-attachments/assets/0c927c76-4d12-4ae4-a786-f4b4a10534e9" />

**Customers through the API Gateway**

<img width="565" height="547" alt="Screenshot 2026-10-12 141017" src="https://github.com/user-attachments/assets/f43cb17c-efa5-4ea5-9a96-14452b5a49ff" />

**Accounts through the API Gateway**

<img width="592" height="1027" alt="Screenshot 2026-10-12 141028" src="https://github.com/user-attachments/assets/3907a388-5578-469a-a10b-d78b523e4398" />

**Swagger UI: customer API**

<img width="1853" height="330" alt="Screenshot 2026-10-12 140939" src="https://github.com/user-attachments/assets/0890c242-0768-4e24-8bd9-2e50ee4de04f" />

**Swagger UI: account API**

<img width="1816" height="306" alt="Screenshot 2026-10-12 140949" src="https://github.com/user-attachments/assets/eee1ae3e-02d9-45a6-88b2-a18a44913d2d" />

**Swagger UI: chatbot API**

<img width="1827" height="927" alt="Screenshot 2026-10-12 141101" src="https://github.com/user-attachments/assets/0e0a4b65-3e9d-4711-9add-b70a284eb6b5" />

**Discord: accounts of a customer**

<img width="1362" height="773" alt="Screenshot 2026-10-12 230743" src="https://github.com/user-attachments/assets/c8175a32-b3ce-42e1-9d05-991566a9dbf7" />

**Discord: list of customers**

<img width="405" height="235" alt="Screenshot 2026-10-12 194127" src="https://github.com/user-attachments/assets/9ff26bbd-8c54-4f73-8930-3082655b55ad" />

**Angular accounts list**

<img width="1915" height="961" alt="Screenshot 2026-10-12 212036" src="https://github.com/user-attachments/assets/873513ac-8771-42f1-b276-2e27ae8dd019" />

## Contributing
1. Fork the repository and create a feature branch.
2. Commit and push your changes.
3. Open a pull request against `main`.

## License
This project is currently unlicensed. Contact the repository owner about use, distribution and contributions.
