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

## Status (session 4)

Project created: it starts, registers in Eureka, reads the Config Server when it runs, and exposes a check endpoint and Swagger. Business logic comes after the design is validated.

The version follows the team template (Boot 3.5.6, springdoc 2.8.9) rather than the 3.3.x / 2.6.0 first planned, so every Java service uses the same Spring Cloud release train.

## Run it

```bash
cd Backend/ms1-household-service
./mvnw spring-boot:run            # Windows: mvnw.cmd spring-boot:run
```

- Check endpoint: http://localhost:8081/api/v1/hello
- Swagger UI: http://localhost:8081/swagger-ui.html
- Health: http://localhost:8081/actuator/health

Without Eureka or the Config Server running, the service still starts (it only logs a connection warning). With PostgreSQL running, start it with the `db` profile: `./mvnw spring-boot:run -Dspring-boot.run.profiles=db`.

To register with a Eureka server on another PC, pass its address and your own network IP:

```powershell
$env:EUREKA_URL="http://<EUREKA_PC_IP>:8761/eureka"; .\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--eureka.instance.ip-address=<YOUR_IP>"
```

## Next steps (shared work)

- Document API contracts, events and dependency failure behavior before adding business logic.
- Every member contributes at least one personal commit to shared MS1; coordinate tasks and changes across the team.
- Verify startup, the hello response, OpenAPI and discovery registration; commit from your own account.

See the [project overview](../../README.md) for the agreed architecture, technologies and team responsibilities.
