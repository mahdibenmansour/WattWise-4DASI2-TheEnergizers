package tn.wattwise.marketplace;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.netflix.appinfo.HealthCheckHandler;
import com.netflix.appinfo.InstanceInfo.InstanceStatus;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT, properties={
    "eureka.client.register-with-eureka=false", "eureka.client.fetch-registry=false",
    "spring.datasource.hikari.connection-timeout=1000", "spring.datasource.hikari.validation-timeout=500",
    "LOCAL_DEMO_PASSWORD=demo12345"
})
@org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability
@ActiveProfiles({"local","eureka"})
class MonitoringIntegrationTest {
    static final EmbeddedPostgres postgres;
    static {
        try { postgres=EmbeddedPostgres.builder().start(); }
        catch(Exception e) { throw new ExceptionInInitializerError(e); }
    }
    @DynamicPropertySource static void database(DynamicPropertyRegistry p) {
        p.add("spring.datasource.url", () -> postgres.getJdbcUrl("postgres","postgres"));
        p.add("spring.datasource.username", () -> "postgres");
        p.add("spring.datasource.password", () -> "");
    }
    @AfterAll static void stop() throws Exception { postgres.close(); }
    @LocalServerPort int port;
    @Autowired ObjectMapper json;
    @Autowired HealthCheckHandler healthHandler;
    final HttpClient client=HttpClient.newHttpClient();
    HttpResponse<String> get(String path, boolean authenticated) throws Exception {
        var request=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path));
        if(authenticated) request.header("Authorization", "Basic "+Base64.getEncoder().encodeToString("admin:demo12345".getBytes(StandardCharsets.UTF_8)));
        return client.send(request.GET().build(), HttpResponse.BodyHandlers.ofString());
    }
    @Test void monitoringAndDatabaseFailurePropagateToEureka() throws Exception {
        var health=get("/actuator/health",false);
        assertEquals(200,health.statusCode());
        var body=json.readTree(health.body());
        assertEquals("UP",body.path("status").asText());
        assertEquals("UP",body.path("components").path("db").path("status").asText());
        var info=get("/actuator/info",false);
        assertEquals(200,info.statusCode());
        assertEquals("ms7-marketplace-service",json.readTree(info.body()).path("app").path("name").asText());
        assertEquals("1.0.0",json.readTree(info.body()).path("app").path("version").asText());
        var scrape=get("/actuator/prometheus",false);
        assertEquals(200,scrape.statusCode());
        assertTrue(scrape.body().contains("jvm_memory_used_bytes"));
        assertTrue(scrape.body().contains("application=\"ms7-marketplace-service\""));
        assertEquals(401,get("/actuator/metrics",false).statusCode());
        assertEquals(200,get("/actuator/metrics/jvm.memory.used",true).statusCode());
        assertEquals(404,get("/actuator/env",true).statusCode());
        assertEquals(InstanceStatus.UP,healthHandler.getStatus(InstanceStatus.UP));
        postgres.close();
        var down=get("/actuator/health",false);
        assertEquals(503,down.statusCode());
        assertEquals("DOWN",json.readTree(down.body()).path("components").path("db").path("status").asText());
        assertEquals(InstanceStatus.DOWN,healthHandler.getStatus(InstanceStatus.UP));
    }
}
