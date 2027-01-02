# MS3 — Solar Panel Management

Solar installations, panels, daily production, self-consumption, exports and estimated savings.

| Setting | Value |
|---|---|
| Owner | Farouk |
| Service name | `ms3-solar-service` |
| Port | 8083 |
| Technology | Java 17 · Spring Boot 3.5 · Spring Cloud 2025.0 · Maven |
| Database | PostgreSQL `solar_db` (used only by MS3) |
| Package | `tn.esprit.wattwise.solar` |

## Run it

MS3 needs PostgreSQL. Eureka, the Config Server, RabbitMQ and MS2 are optional: MS3 works without them.

```bash
docker compose up -d postgres rabbitmq      # from the repository root
cd Backend/ms3-solar-service
DEMO_DATA=true ./mvnw spring-boot:run       # PowerShell: $env:DEMO_DATA="true"; .\mvnw.cmd spring-boot:run
```

- Swagger UI: http://localhost:8083/swagger-ui.html
- Health: http://localhost:8083/actuator/health
- Through the gateway: http://localhost:8080/api/v1/solar/installations?householdId=12
- Tests (no database needed): `./mvnw test`

`DEMO_DATA=true` accepts households 1 and 12 without waiting for MS1's events. `MESSAGING_ENABLED=false` runs MS3 without RabbitMQ.

## API · base `/api/v1/solar`

| Method | URI | Codes |
|---|---|---|
| POST | `/installations` | 201, 400, 404 |
| GET | `/installations?householdId=` | 200 |
| GET | `/installations/{id}` | 200, 404 |
| PUT | `/installations/{id}` | 200, 400, 404, 409 |
| PATCH | `/installations/{id}/status?status=` | 200, 404 |
| POST | `/installations/{id}/production` | 201, 400, 404, 409 |
| GET | `/installations/{id}/production?from=&to=` | 200, 400, 404 |
| GET | `/installations/{id}/balance?month=2026-12` | 200, 404 |
| GET | `/installations/{id}/savings?month=2026-12` | 200, 404 |

Errors use ProblemDetail plus an `error` code, like MS2, MS5 and MS6.

## Business rules

- `selfConsumedKWh + exportedKWh` must not exceed `producedKWh`.
- One record per installation and per day, on or after the installation date.
- Only an `ACTIVE` installation accepts production; exporting needs a grid connection.
- `avoidedCost = selfConsumedKWh x rate` and `exportCredit = exportedKWh x rate`, before tax. The rate is the price of the MS2 tier that contains `wattwise.solar.reference-monthly-kwh` (200 kWh).

## Design

Class diagram: [Documentation/Diagrams/class-diagrams/ms3-solar-service](../../Documentation/Diagrams/class-diagrams/ms3-solar-service/)

Differences from the diagram: the balance and the savings are calculated from the production records on each request instead of being stored, so they can never disagree with them. The last rate received from MS2 is kept in `TariffSnapshot`.

## Interactions

| Direction | With | Mode | Data | If the other side is down |
|---|---|---|---|---|
| Out | MS2 `GET /api/v1/tariffs/current` | Sync (OpenFeign + Resilience4j) | Current STEG rate | Last known rate, then the default one. `tariffSource` says which: `LIVE`, `LAST_KNOWN`, `DEFAULT` |
| In | MS1 `HouseholdCreated`, `MeterRegistered`, `HouseholdDeleted` | Async (queue `ms3.household-events`) | Local household copy, cleanup | Events wait in the queue |
| Out | `SolarProductionRecorded` for MS5 ([contract](../../contracts/events/solar-production-recorded.v1.json)) | Async (RabbitMQ, outbox) | Production of one day | Event stays in the outbox |
| In | MS7 `GET /installations/{id}` | Sync, display only | Installation summary | MS7 still shows the request |

Not done yet: checking that the household belongs to the user (`household_ids` claim of the JWT).
