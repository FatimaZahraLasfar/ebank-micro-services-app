# Credit request flow

## Run
1. `export INTERNAL_SERVICE_TOKEN=<long random value>` in every backend terminal. The bot also needs its Telegram, Gemini and Discord variables.
2. `docker compose up -d` (Keycloak on 8080, Kafka on 9092). The realm is imported from `keycloak/`. If an `ebank-realm` already exists it is kept: run `docker compose down -v` first (this erases Keycloak and Kafka data).
3. Start with `mvn spring-boot:run`, in order: discovery, gateway, customer, ebank, credit, notification, bot.
4. `cd angular-front && npm ci && npm start`, then open http://localhost:4200.

Kafka: topic `credit-events` (key = request reference), dead letters in `credit-events.DLT`, broker `localhost:9092`.

## Demo accounts (password `demo123`, demo only)
client1 (customer 1), client2 (customer 2), advisor1.

Customer data is in memory: after restarting customer-service, link Telegram again.

## Test scenarios
1. client1 submits in Angular. Then Telegram page, `/link CODE`, `/credit`, amount, months, `CONFIRM`.
2. Both requests appear in "My requests" and in advisor1 Credit management.
3. `/credit`, then `/cancel` before `CONFIRM`: no request created.
4. client2 cannot read client1's reference (404) or call the advisor API (403).
5. Stop notification-service, decide the Telegram request, restart: the notification arrives.
6. Replay the same event (same `eventId`) in Kafka: no duplicate notification.
7. Extension: `/status` shows the client's own requests.

## Architecture
```mermaid
flowchart LR
  A[Angular] -->|OIDC| K[Keycloak]
  A -->|JWT| G[Gateway] --> C[credit-service]
  T[Telegram] --> B[ebank-bot] -->|MCP + internal token| C
  A --> G --> U[customer-service]
  C -->|resolve chat id| U
  C --> D[(credit DB)]
  C -->|after commit| Q[[credit-events]] --> N[notification-service]
  G --> N
```

## Screenshots
To add after running the scenarios.

## Reliability
Events are saved in an outbox table with the request and published every 5 seconds, so a Kafka outage does not lose them.
