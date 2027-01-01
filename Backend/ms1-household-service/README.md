# MS1 — User, Household & Meter Management

Households, members, electricity meters, appliances and household energy profiles.

| Setting | Agreed value |
|---|---|
| Owner | Shared by the team |
| Service name | `ms1-household-service` |
| Port | 8081 |
| Technology | Java 17 · Spring Boot 3.5.6 · Spring Cloud 2025.0.0 · Maven (same template as MS3, MS4, MS6) |
| Database | PostgreSQL `household_db` (exclusive to this service) |
| Package | `tn.esprit.wattwise.household` |

## Status

| Part | State |
|---|---|
| Electricity meters, `MeterRegistered` event | Done |
| Outbox for all MS1 events (`EventPublisher`) | Done |
| `Household` table | Done; its API, `HouseholdCreated` and `HouseholdDeleted` are to do |
| Members and roles, appliances, energy profile, Keycloak claim | To do |

## Run it

PostgreSQL is now required (`docker compose up -d postgres` from the repository root). The `dev` profile adds a demo household (id 1) and does not need RabbitMQ:

```bash
cd Backend/ms1-household-service
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

- Swagger UI: http://localhost:8081/swagger-ui.html
- Check endpoint: http://localhost:8081/api/v1/hello
- Tests (in-memory database): `./mvnw test`

To register with a Eureka server on another PC, pass its address and your own network IP:

```powershell
$env:EUREKA_URL="http://<EUREKA_PC_IP>:8761/eureka"; .\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--eureka.instance.ip-address=<YOUR_IP>"
```

## Meters API (`/api/v1`)

| Method | Endpoint | Codes |
|---|---|---|
| POST | `/households/{householdId}/meters` | 201, 400, 404, 409 number already registered |
| GET | `/households/{householdId}/meters` | 200, 404 |
| GET | `/households/{householdId}/meters/{meterId}` | 200, 404 |
| PUT | `/households/{householdId}/meters/{meterId}` | 200, 400, 404, 409 deactivated |
| PATCH | `/households/{householdId}/meters/{meterId}/deactivate` | 204, 404 |

- `meterNumber` is unique on the platform and cannot change. A deactivated meter is kept, because past consumption refers to it.
- Registering a meter publishes [`MeterRegistered`](../../contracts/events/meter-registered.v1.json), so MS2 accepts its readings.
- Not done yet: "only the OWNER manages meters". It needs members and the Keycloak token; until then the endpoints are open.

## Publish another MS1 event

Inside a `@Transactional` method:

```java
events.publish("ApplianceAdded", "appliance.added", new ApplianceAddedPayload(...));
```

See the [project overview](../../README.md) for the agreed architecture, technologies and team responsibilities.
