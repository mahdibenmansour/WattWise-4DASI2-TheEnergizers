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

## Run locally

1. MongoDB: `docker compose up -d mongo` (from the repository root)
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

Config Server client, Keycloak, RabbitMQ events (`OutageIncidentUpdated`, consuming `HouseholdDeleted`) and
incident clustering by radius are planned for later sessions.
