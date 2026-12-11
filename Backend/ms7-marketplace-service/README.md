# MS7 Energy Marketplace — v1

Mahdi's Spring Boot service for finding electricians and companies, contacting them,
and reviewing their work. Java 17+, PostgreSQL, Flyway migrations, port **8087**.

## Start on your laptop

Install JDK 17 or 21 and set JAVA_HOME. Maven wrapper scripts are included.
From the repository root, open a terminal:

```powershell
cd Backend/ms7-marketplace-service
```

Start PostgreSQL using **one** option:

- From this service folder, with Docker installed: `docker compose up -d --wait`.
  This starts only MS7's database on port 5432, with a persistent volume.
- If the team's PostgreSQL is running, use its existing `marketplace_db` database.
- With local PostgreSQL, create `marketplace_db` and configure the connection below.

Connection environment variables:

| Variable | Local default |
|---|---|
| DB_URL | jdbc:postgresql://localhost:5432/marketplace_db |
| DB_USER | wattwise |
| DB_PASSWORD | wattwise |

Flyway creates tables automatically, but the database must already exist.
These defaults are development credentials. Do not start two databases on port 5432.
Then run in PowerShell:

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

On macOS/Linux, replace `.\mvnw.cmd` with `sh mvnw`.
Alternatively, after building:

```powershell
java -jar target/ms7-marketplace-service-1.0.0.jar --spring.profiles.active=local
```

Local mode binds to 127.0.0.1 and needs no Keycloak, gateway or discovery server.
Eureka registration is opt-in through the additional `eureka` profile (see below).
Ctrl+C stops the application. Database data survives restarts. `docker compose down`
keeps the data volume; adding `-v` deletes it.

## Register MS7 with Eureka

Spring Cloud 2025.0.0 matches the existing discovery server and Spring Boot 3.5.6.
The `eureka` profile enables registration and registry fetching. Without it, MS7
and the existing tests remain standalone and do not contact Eureka.

Start the existing registry in a separate terminal, from the repository root:

```powershell
cd Backend/discovery-service
.\mvnw.cmd spring-boot:run
```

Keep PostgreSQL running. Stop any old MS7 process on 8087, then in a second terminal:

```powershell
cd Backend/ms7-marketplace-service
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local,eureka"
```

In Git Bash use `./mvnw.cmd` instead of `.\mvnw.cmd`.
Open http://localhost:8761 and wait for `MS7-MARKETPLACE-SERVICE` to appear as UP.
The registry API is http://localhost:8761/eureka/apps/MS7-MARKETPLACE-SERVICE;
MS7's hello and Swagger remain on http://localhost:8087/api/v1/hello and /docs.
Gracefully stopping MS7 deregisters it; abrupt termination may leave a stale entry
until Eureka's lease handling removes it. Actuator health, including PostgreSQL, is propagated to Eureka.

Configuration:

| Variable | Default | Purpose |
|---|---|---|
| EUREKA_URL | http://localhost:8761/eureka/ | Registry URL reachable from MS7 |
| EUREKA_INSTANCE_HOSTNAME | localhost | MS7 address reachable by discovery clients |

For container deployments use `SPRING_PROFILES_ACTIVE=eureka` with JWT settings,
`EUREKA_URL=http://discovery-service:8761/eureka/` and a reachable MS7 hostname,
such as its Compose service name. Do not use the loopback-bound local profile for
cross-container traffic. Root Compose does not yet start MS7. Gateway route
alignment remains separate: registration alone does not fix its
`/api/v1/marketplace/**` route versus the current `/api/v1/profiles` etc. endpoints.

## Team hotspot shortcut

For the current team hotspot, start MS7 with `local,team` (keep this order):

```bash
./mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local,team
```

PowerShell: use `.\mvnw.cmd` instead. In IntelliJ set Active profiles to
`local,team`, remove old network program arguments, then use Run normally.
Stop any existing MS7 process on 8087 first and keep PostgreSQL running.

The team profile binds to all network interfaces, registers with
`http://172.20.10.2:8761/eureka/`, and advertises `172.20.10.8` as both hostname
and IP. These are hotspot-specific defaults, not automatic address detection.
Override `EUREKA_URL` and `MS7_HOST_IP` when addresses change; existing environment
variables or command-line arguments override the file's defaults. No Avast/Maven
trust-store override is required unless your machine actually has a certificate error.

This is a trusted-LAN demo using local Basic accounts, not a production deployment.
Allow inbound TCP 8087 on the Private network. Plain `local` stays loopback-only
and does not register with Eureka. The separate `eureka` profile remains available
for other registry configurations; do not combine it with `team`.

## Swagger and demo accounts

- Swagger: http://localhost:8087/docs
- OpenAPI JSON: http://localhost:8087/docs-json
- Hello: http://localhost:8087/api/v1/hello returns `{"message":"Hello from Marketplace"}`.

In local mode click **Authorize** in Swagger. Accounts:

| Username | Role | Use |
|---|---|---|
| admin | ADMIN | Categories and verification |
| professional | USER | Create profiles and reply |
| customer | USER | Browse, swipe, message and review |
| customer2 | USER | Test privacy between users |

All local passwords are `demo12345`; override with LOCAL_DEMO_PASSWORD.
Logout in Swagger before authorizing as another account. Only hello and documentation
are public. Business endpoints require authentication. These accounts only exist
with the explicit `local` profile.

## First full flow

1. As admin, POST `/api/v1/categories` with
   `{"name":"Electrical repairs","description":"Home wiring and repairs"}`. Save categoryId.
2. As professional, POST `/api/v1/profiles` with the actual category ID:

```json
{
  "name": "Tunis Electrician",
  "type": "ELECTRICIAN",
  "description": "Electrical repairs and solar wiring",
  "phone": "+216 20123456",
  "city": "Tunis",
  "governorate": "Tunis",
  "latitude": 36.8,
  "longitude": 10.18,
  "serviceRadiusKm": 25,
  "categoryIds": [1]
}
```

3. Optionally POST `/api/v1/profiles/{id}/photos` with
   `{"imageUrl":"https://example.com/work.jpg","position":0}`.
4. As admin, POST `/api/v1/admin/profiles/{id}/verifications` with
   `{"decision":"APPROVED","reason":"Documents checked"}`.
5. As customer, GET `/api/v1/profiles`, then POST `/api/v1/swipes` with
   `{"profileId":1,"direction":"RIGHT"}` (use the actual ID). Save conversation.conversationId.
6. POST `/api/v1/conversations/{id}/messages` with `{"content":"Can you repair my wiring?"}`.
   As professional, reply and mark the customer's message read with
   PATCH `/api/v1/conversations/{id}/messages/{messageId}/read`.
7. As customer, POST `/api/v1/conversations/{id}/reviews` with
   `{"rating":5,"comment":"Great service"}`. GET `/api/v1/profiles/{id}/reputation`.

For an automatic demo, with Python 3 and the local API running:

```powershell
python scripts/demo.py
```

Each run creates a fresh category, profile, conversation, messages and review,
leaving them in the database for inspection in Swagger.

## API overview

All paths start with `/api/v1`. Lists return `items`, `page`, `size`.
Pages start at 0, default size is 20, maximum size is 100.

| Path | Operations |
|---|---|
| /categories | GET list; POST create (admin) |
| /categories/{id} | PUT edit; DELETE unused category (admin) |
| /profiles | GET discovery; POST create own profile |
| /profiles/mine | GET your profiles, including pending and archived |
| /profiles/{id} | GET details/photos/categories/reputation; PUT edit; DELETE archive |
| /profiles/{id}/photos | POST photo URL and position (0–19) |
| /profiles/{id}/photos/{photoId} | DELETE photo |
| /profiles/{id}/verification-history | GET decisions (owner/admin) |
| /admin/profiles?status=PENDING | GET moderation queue (admin) |
| /admin/profiles/{id}/verifications | POST decision and reason (admin) |
| /swipes | POST LEFT/RIGHT; GET your history |
| /conversations | GET your conversations |
| /conversations/{id} | GET conversation |
| /conversations/{id}/status | PATCH ACTIVE/CLOSED/BLOCKED |
| /conversations/{id}/messages | GET chronological messages; POST message |
| /conversations/{id}/messages/{messageId}/read | PATCH recipient read receipt |
| /conversations/{id}/reviews | POST customer review |
| /reviews/{id} | PUT or DELETE own review |
| /profiles/{id}/reviews | GET reviews |
| /profiles/{id}/reputation | GET reviewCount and averageRating |

Discovery filters: q (name/description), city, governorate, categoryId,
type (ELECTRICIAN or COMPANY). Example:
`/api/v1/profiles?city=Tunis&categoryId=1&type=ELECTRICIAN&page=0&size=10`.

## Business rules

- New profiles are PENDING. Discovery shows approved, unarchived profiles only.
  Owners/admins can view other statuses. Editing profile details or photos requires
  approval again; editing cannot remove a suspension.
- Owners alone edit profiles. Admins cannot verify their own profiles. Every admin
  decision records identity, reason and time. Decisions: APPROVED, REJECTED, SUSPENDED.
- LEFT records a skip. RIGHT creates or reopens one conversation per customer/profile.
  Concurrent/repeated right swipes reuse it. Self-swiping is rejected.
- Either participant can close/block a conversation. Only the blocker can unblock it.
  Swiping cannot bypass a block. Sending requires ACTIVE status and an approved,
  unarchived professional profile.
- Only participants can read conversations, even after profile archival. Admins do
  not get access to private messages. Only recipients mark messages read, idempotently.
- Reviews belong to the conversation customer, one per conversation, rating 1–5.
  Reviewers can edit/delete their own reviews. No booking/payment record exists yet,
  so reviews do not claim to verify completed paid work.
- Archiving retains messages/reviews. Referenced categories cannot be deleted.
  Foreign keys, unique constraints, transactions and row locks protect consistency.
- User identity comes from authentication, never request bodies. Invalid input: 400;
  unauthenticated: 401; forbidden: 403; missing record: 404; conflict: 409.

## Keycloak mode

Without `local`, the API validates JWT bearer tokens. Set KEYCLOAK_ISSUER_URI
(default http://localhost:8180/realms/wattwise) and actual database credentials.
User identity is JWT sub; admins need the exact Keycloak realm role ADMIN.
Signature, expiry and issuer are checked. Demo Basic accounts are not accepted.
Use HTTPS at the deployment ingress; local mode is only for local demonstrations.

A Dockerfile builds with Java 21: `docker build -t ms7-marketplace-service .`.
Pass database and issuer environment variables when running the image; their
addresses must be reachable inside the container. Root Compose and MS1–MS6 are unchanged.

## Tests and code

`.\mvnw.cmd clean verify` starts temporary real PostgreSQL databases and HTTP servers;
no Docker or existing database is needed for tests. The first run downloads test
binaries. Windows may need the Visual C++ 2013 runtime; Linux tests must run non-root.
Tests cover the customer journey, permissions, validation, moderation, pagination,
blocking, concurrent swipes/reviews, Swagger and signed JWTs (including wrong issuer,
expiry and signature). JWT tests use a local OIDC/JWKS fixture, not live Keycloak.

Controllers expose REST routes, services enforce business rules, MarketplaceRepository
runs parameterized Spring JDBC SQL, ApiModels holds validated request/response records.
Schema migrations live in src/main/resources/db/migration.

V1 scope: REST and PostgreSQL. Photos are URLs, not uploads. Messaging uses REST,
not WebSockets. Distance ranking, notifications, Config Server integration and
RabbitMQ remain future work. This service does not include a frontend.

## Actuator and Prometheus

Start as before: `./mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local,team`.
Use `local,eureka` for another registry, or `local` for standalone mode.

| Endpoint on port 8087 | Access | Result |
|---|---|---|
| /actuator/health | Public | Aggregate health with PostgreSQL and disk details; HTTP 503 when DOWN |
| /actuator/info | Public | Application name, version, description and team |
| /actuator/prometheus | Public | Prometheus scrape text with application tag |
| /actuator/metrics | Authenticated | Available metric names; append /jvm.memory.used for an example |

For local metrics use HTTP Basic with one of the demo accounts; outside local mode
use a valid JWT. Only health, info, metrics and prometheus are exposed; env,
heapdump and shutdown are not exposed. Public health details and scrape access
follow the workshop guide and should be reviewed before internet deployment.

Both eureka and team profiles publish the Actuator health/info URLs and metadata
`prometheus-scrape=true`, `prometheus-path=/actuator/prometheus`. The Eureka client
propagates aggregate health, including PostgreSQL failure, rather than treating
the hello response as health. A DB failure after startup becomes DOWN on the next
health/registration update; allow for connection timeout, heartbeat and registry
cache delays (it is not an exact 30-second guarantee). Restoring the database
allows health to recover. A DB unavailable at initial startup can prevent Flyway
and the application from starting at all.

Prometheus must still be configured to scrape this instance; Eureka metadata alone
does not create a scrape job. For a static target use your current reachable
Wi-Fi IP and port 8087, with metrics_path `/actuator/prometheus`. Grafana reads
the Prometheus data source, not MS7 directly. This change does not deploy either tool.

`MonitoringIntegrationTest` verifies public health/info/scrape, protected metrics,
and DB-failure HTTP status plus the Eureka health-check handler using disposable
PostgreSQL. It does not stop your working marketplace database.
