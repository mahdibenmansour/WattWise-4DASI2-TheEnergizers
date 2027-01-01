# MS2 — Consumption & Bills

Meter readings, measured consumption, STEG bill estimates and forecasts.

| Setting | Value |
|---|---|
| Service name | `ms2-consumption-service` |
| Port | 8082 |
| Technology | Java 17 / Spring Boot 3.5 / Maven |
| Database | MySQL `consumption_db` (exclusive to this service) |
| Package | `tn.wattwise.ms2` |

## Run

MySQL must be running (XAMPP or the `mysql` container). The `dev` profile adds demo data (household 12, meter 3) and does not need RabbitMQ:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Then open <http://localhost:8082/swagger-ui.html>. Tests use an in-memory database: `./mvnw test`.

Or with Docker, from the repository root. This also starts MySQL, RabbitMQ and Eureka, and loads the demo data (stop XAMPP's MySQL first, port 3306 must be free):

```bash
docker compose up -d --build ms2-consumption-service
```

| Variable | Default |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | local `consumption_db`, `root`, empty |
| `EUREKA_URL` | `http://localhost:8761/eureka` |
| `RABBITMQ_HOST`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD` | `localhost`, `guest`, `guest` |
| `MESSAGING_ENABLED` | `true` (`false` in `dev`): when false, events wait in the outbox |

## API (`/api/v1`)

| Method | Endpoint | Codes |
|---|---|---|
| POST | `/consumption/readings` | 201, 400, 403 other household, 404 unknown meter, 409 same date, 422 lower than previous |
| GET | `/consumption/readings/{householdId}?from&to&page&size` | 200, 404 |
| GET | `/consumption/history/{householdId}?periodType&from&to&page&size` | 200, 404 |
| GET | `/consumption/compare/{householdId}?period=2026-10` | 200, 404 |
| GET | `/consumption/forecast/{householdId}?months=3` | 200, 404, 422 not enough history |
| GET | `/tariffs/current` | 200, 404 |
| POST | `/tariffs` | 201, 400, 409 overlapping dates |
| POST | `/bills/estimates` | 201, 404, 422 no active tariff |
| GET | `/bills/{householdId}?page&size` | 200 |
| GET | `/internal/households/{householdId}/consumption-summary?months=3` (for MS5 and MS4, not routed by the gateway) | 200, 404, 422 |

Errors use ProblemDetail plus an `error` code, e.g. `NO_ACTIVE_TARIFF`.

## Business rules

- A meter index never goes down. A forgotten old reading can be added later if it fits between its neighbours.
- `consumedKWh = index(end) - index(start)`. When the meter was not read on the last day of a month, the index of that day is interpolated between the two nearest readings. `complete=false` marks a partly measured month.
- `Bill = energy + fixed fee + taxes`, using the plan valid at the end of the period. Taxes = VAT on the fixed fee, VAT on the energy and the surcharges per kWh.
- STEG prices the **whole** month at the rate of the tier reached (`pricingMode: WHOLE_CONSUMPTION`): 300 kWh cost 300 x 0.218, not a sum of tiers. `PROGRESSIVE` plans, the default, add the tiers up.
- Only one tariff plan applies per date. A new plan ends the current open-ended one the day before it starts.
- Forecast of the next month = mean of the moving average and the linear trend over the last N complete months.

### STEG prices

Tariffs are data. The official residential grid, [`steg-residential-2022-05.json`](src/main/resources/tariffs/steg-residential-2022-05.json), is saved at the first start (`wattwise.tariffs.load-official=false` to skip it). Source: [STEG, low voltage, in force since 1 May 2022](https://www.steg.com.tn/fr/page/les-tarifs-d%C3%A9lectricit%C3%A9), read on 1 January 2027. When STEG changes its prices, enter the new grid with `POST /tariffs`.

| kWh in the month | Price (TND/kWh, before tax) | VAT on energy | Surcharges (TND/kWh) |
|---|---|---|---|
| 1-50 | 0.062 | 7 % | 0.005 municipal |
| 51-100 | 0.096 | 7 % | 0.005 municipal |
| 101-200 | 0.176 | 7 % | 0.005 municipal + 0.005 energy transition fund |
| 201-300 | 0.218 | 7 % | same |
| 301-500 | 0.341 | 13 % | same |
| above 500 | 0.414 | 13 % | same |

Limits of the estimate:

- The plan assumes a **2 kVA** meter: fixed fee 2 x 0.700 TND + 19 % VAT. MS2 does not know the subscribed power, which stays in MS1. Above 2 kVA the fee is higher and the two cheapest prices do not apply (0.176 from the first kWh).
- Residential use only, without the radio-television contribution (RTT) or any other amount that is not on the STEG tariff page.

## Events (exchange `wattwise.events`)

| Direction | Event | Routing key | Effect |
|---|---|---|---|
| Out | `ConsumptionCalculated` ([contract](../../contracts/events/consumption-calculated.v1.json)) | `consumption.calculated` | Sent through the outbox for each monthly record created or corrected |
| In | `MeterRegistered` (`householdId`, `meterId`) | `meter.registered` | Adds the meter to the local `MeterRef` copy |
| In | `HouseholdDeleted` (`householdId`) | `household.deleted` | Deletes all MS2 data of the household |

MS2 never calls MS1. If RabbitMQ is down, events wait in `outbox_events`. A failing incoming message is tried 3 times, then goes to `<queue>.dlq`.

## Not done yet

JWT validation and the check that the caller belongs to the household (Keycloak session): until then every endpoint is open.
