# MS6 — Power Cut Reporting

GPS outage reports, incident clustering and area reliability metrics.

| Setting | Value |
|---|---|
| Service name (Eureka) | `ms6-outage-service` |
| Port | 8086 |
| Technology | Java 17 / Spring Boot 3.5.6 / Spring Cloud 2025.0.0 / Maven |
| Database | MongoDB `wattwise_outages`, collection `outage_reports` (exclusive to this service) |
| Package | `tn.esprit.wattwise.outage` |
| Gateway route | `/api/v1/outages/**` → `lb://ms6-outage-service` (already in `api-gateway` `RoutesConfig`) |

## Code layout

| Package | Role |
|---|---|
| `model` | `OutageReport` MongoDB document (2dsphere index on `location`, index on `householdId`) and `OutageStatus` |
| `dto` | `OutageReportRequest` (Bean Validation) and `OutageReportResponse` |
| `repository` | `OutageReportRepository` (Spring Data `MongoRepository`) |
| `service` | `OutageReportService`, all business rules |
| `controller` | `OutageReportController` (REST API) and `HelloController` |
| `exception` | Custom exceptions and `GlobalExceptionHandler` returning `ProblemDetail` |
| `messaging` | RabbitMQ: exchange/queue config, event envelope, outbox + relay, `HouseholdDeleted` listener |

## Endpoints (base `/api/v1/outages`)

| Method | Path | Success | Errors |
|---|---|---|---|
| POST | `/reports` | 201 | 400 |
| GET | `/reports?householdId=` | 200 | 400 (bad id type) |
| GET | `/reports/{id}` | 200 | 404 |
| PUT | `/reports/{id}` | 200 | 400, 404 |
| DELETE | `/reports/{id}` | 204 | 404 |
| PATCH | `/reports/{id}/restore` | 200 | 404, 409 |
| GET | `/active` | 200 | |

`householdId` is only an id: household data belongs to MS1. Location is sent as `latitude`/`longitude`
and stored as a GeoJSON point (x = longitude, y = latitude).

## Events (RabbitMQ)

All events go through the shared topic exchange `wattwise.events` and use the team envelope:

```json
{ "eventId": "uuid", "eventType": "...", "version": 1, "occurredAt": "2026-12-01T10:00:00Z", "payload": { } }
```

| Direction | Event | Routing key | Queue | Effect |
|---|---|---|---|---|
| Out → MS5 | `OutageIncidentUpdated` | `outage.incident.updated` | (consumer's own) | Sent when a report is CREATED, UPDATED, RESTORED or DELETED |
| In ← MS1 | `HouseholdDeleted` | `household.deleted` | `ms6.household-deleted` | The household's reports are kept but anonymised (`householdId` = null) |

`OutageIncidentUpdated` payload: `reportId`, `householdId`, `latitude`, `longitude`, `status`, `action`,
`startedAt`, `restoredAt`. For now one incident = one report; grouping nearby reports into incidents is planned.

**Publishing (outbox).** The service never calls RabbitMQ directly. After saving a report it writes the
event to the `outbox_events` collection; `OutboxRelay` sends waiting events every 2 seconds and sets
`publishedAt`. If RabbitMQ is down, events wait and leave when it is back.
Limit: the local MongoDB is a single server (no multi-document transactions), so the report and its
outbox event are two writes; a crash exactly between them could lose that one event. A replica set
would allow both writes in one transaction.

**Consuming.** `HouseholdDeletedListener` stores each handled `eventId` in `processed_events` and ignores
duplicates. A message that fails 3 times (for example invalid JSON) is sent to the dead-letter exchange
`wattwise.events.dlx` and lands in `ms6.household-deleted.dlq`.

**Test without MS1.** In the RabbitMQ UI (http://localhost:15672, guest / guest): Exchanges →
`wattwise.events` → Publish message, routing key `household.deleted`, property
`content_type` = `application/json`, payload:

```json
{ "eventId": "11111111-1111-1111-1111-111111111111", "eventType": "HouseholdDeleted", "version": 1,
  "occurredAt": "2026-12-01T10:00:00Z", "payload": { "householdId": 1 } }
```

Publishing the same message twice shows the duplicate being ignored in the MS6 log. To see MS6's own
events, create a queue (e.g. `debug.outage-events`), bind it to `wattwise.events` with
`outage.incident.updated`, call the API, then use Get messages on that queue.

## Metrics (Prometheus / Grafana)

`/actuator/prometheus` exposes Spring Boot's metrics plus two business metrics from `metrics/OutageMetrics`:
`outage_reports_active` (gauge) and `outage_reports_changes_total{action}` (counter).
MS6 announces `prometheus-scrape: "true"` in its Eureka metadata, so Prometheus finds it through Eureka.
See [monitoring/README.md](../../monitoring/README.md) for the Grafana dashboard.

## Run locally

1. MongoDB and RabbitMQ: `docker compose up -d mongo rabbitmq` (from the repository root)
2. `Backend/discovery-service`: `.\mvnw spring-boot:run`
3. `Backend/ms6-outage-service`: `.\mvnw spring-boot:run`
4. `Backend/api-gateway`: `.\mvnw spring-boot:run`

Check:
- Eureka dashboard: http://localhost:8761 (shows `MS6-OUTAGE-SERVICE`)
- Swagger UI: http://localhost:8086/swagger-ui.html
- Health: http://localhost:8086/actuator/health
- Through the gateway: http://localhost:8080/api/v1/outages/active

All requests, including error cases, are in [`requests.http`](requests.http).

## Not yet implemented

Config Server client, Keycloak and incident clustering by radius are planned for later sessions.
