# MS7 Energy Marketplace

Spring Boot + Java starter owned by Mahdi, running on port 8087.
No database, Keycloak or other services are required.

## Run locally

Install JDK 17 or 21 and set JAVA_HOME to its installation folder.
From Backend/ms7-marketplace-service:

Windows:
    .\mvnw.cmd clean package
    .\mvnw.cmd spring-boot:run

macOS/Linux:
    sh mvnw clean package
    sh mvnw spring-boot:run

With Maven already installed, you can use mvn instead of the wrapper.
Alternatively, run the built application:
    java -jar target/ms7-marketplace-service-0.1.0.jar

## Try it

- API: http://localhost:8087/api/v1/hello
- Swagger: http://localhost:8087/docs
- OpenAPI JSON: http://localhost:8087/docs-json

In Swagger, expand GET /api/v1/hello, click Try it out, then Execute.
The response is HTTP 200 with {"message":"Hello from Marketplace"}.
Stop with Ctrl+C. Marketplace business logic and database integration are future work.
