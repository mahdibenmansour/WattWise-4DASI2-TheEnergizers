# MS1 — User, Household & Meter Management

Households, members, electricity meters, appliances and household energy profiles.

| Setting | Agreed value |
|---|---|
| Owner | Shared by the team |
| Service name | `ms1-household-service` |
| Port | 8081 |
| Technology | Node.js 24 · TypeScript · NestJS 11 · TypeORM |
| Database | PostgreSQL `household_db` (exclusive to this service) |

## Parts

| Part | Folder | State |
|---|---|---|
| Electricity meters, `MeterRegistered` event | `src/meters` | Done |
| Outbox and RabbitMQ relay for all MS1 events | `src/events` | Done |
| Eureka registration, Config Server, errors, Swagger | `src/discovery`, `src/common` | Done |
| Household API, `HouseholdCreated`, `HouseholdDeleted` | `src/households` | Table only |
| Appliances, `ApplianceAdded` | `src/appliances` | To do |
| Members and roles | `src/members` | To do |
| Energy profile | `src/energy-profile` | To do |
| Keycloak token check, `household_ids` claim | `src/auth` | To do |

## Run it

Needs Node.js 22 or later, and PostgreSQL (`docker compose up -d postgres` from the repository root).

```bash
cd Backend/ms1-household-service
npm install
cp .env.example .env      # demo household (id 1), no RabbitMQ needed
npm run start:dev
```

- Swagger UI: http://localhost:8081/swagger-ui.html
- Check endpoint: http://localhost:8081/api/v1/hello
- Tests: `npm test`. They need PostgreSQL and use their own `ms1_test` schema, never the real tables.

Without Eureka or the Config Server, MS1 still starts and only logs a warning.

| Variable | Default | Use |
|---|---|---|
| `DB_URL` | `postgres://wattwise:wattwise@localhost:5432/household_db` | Database |
| `DEMO_DATA` | `false` | Adds one household when there is none |
| `MESSAGING_ENABLED` | `true` | `false`: events wait in the outbox table |
| `RABBITMQ_HOST`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD` | `localhost`, `guest`, `guest` | RabbitMQ |
| `EUREKA_URL`, `EUREKA_ENABLED` | `http://localhost:8761/eureka`, `true` | Eureka |
| `HOST_IP` | first network address | Address given to Eureka, when it runs on another PC |
| `CONFIG_SERVER_URL` | `http://localhost:8888` | Config Server |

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

## Add a part

1. Copy the structure of `src/meters`: entity (table), dto (request and response), service (rules), controller (URLs), module.
2. Add the module to the `imports` of `src/app.module.ts`.
3. Keep the URLs under `/households`, the only MS1 path routed by the gateway.
4. To publish an event, import `EventsModule` and call the publisher inside the same transaction as the change:

```ts
await this.dataSource.transaction(async (tx) => {
  const appliance = await tx.save(Appliance, { ...request, householdId });
  await this.events.publish(tx, 'ApplianceAdded', 'appliance.added', { householdId, applianceId: appliance.id });
});
```

See the [project overview](../../README.md) for the agreed architecture, technologies and team responsibilities.
