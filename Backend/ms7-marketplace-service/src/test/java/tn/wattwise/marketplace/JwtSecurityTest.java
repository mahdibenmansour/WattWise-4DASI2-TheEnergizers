package tn.wattwise.marketplace;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.*;
import com.sun.net.httpserver.HttpServer;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.*;
import static org.junit.jupiter.api.Assertions.*;

/** Real signed tokens and a local OIDC/JWKS server exercise the default JWT configuration. */
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("jwt-test")
class JwtSecurityTest {
    static final EmbeddedPostgres postgres;
    static final HttpServer oidc;
    static final RSAKey key;
    static final String issuer;
    static {
        try {
            postgres=EmbeddedPostgres.builder().start();
            key=new RSAKeyGenerator(2048).keyID("test-key").generate();
            oidc=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
            issuer="http://127.0.0.1:"+oidc.getAddress().getPort();
            oidc.createContext("/",exchange -> {
                String body=exchange.getRequestURI().getPath().equals("/keys")
                    ? new JWKSet(key.toPublicJWK()).toString()
                    : "{\"issuer\":\""+issuer+"\",\"jwks_uri\":\""+issuer+"/keys\",\"id_token_signing_alg_values_supported\":[\"RS256\"]}";
                byte[] data=body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type","application/json");
                exchange.sendResponseHeaders(200,data.length);
                try(var out=exchange.getResponseBody()) { out.write(data); }
            });
            oidc.start();
        } catch(Exception e) { throw new ExceptionInInitializerError(e); }
    }
    @DynamicPropertySource static void properties(DynamicPropertyRegistry p) {
        p.add("spring.datasource.url",() -> postgres.getJdbcUrl("postgres","postgres"));
        p.add("spring.datasource.username",() -> "postgres");
        p.add("spring.datasource.password",() -> "");
        p.add("spring.security.oauth2.resourceserver.jwt.issuer-uri",() -> issuer);
    }
    @AfterAll static void stop() throws Exception { oidc.stop(0); postgres.close(); }
    @LocalServerPort int port;
    String token(RSAKey signingKey,String issuerValue,boolean admin,boolean expired) throws Exception {
        var claims=new JWTClaimsSet.Builder().issuer(issuerValue).subject("external-user-id")
            .issueTime(Date.from(Instant.now().minusSeconds(600)))
            .expirationTime(Date.from(Instant.now().plusSeconds(expired ? -300 : 300)))
            .claim("realm_access",Map.of("roles",admin ? List.of("ADMIN") : List.of("USER"))).build();
        var jwt=new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-key").build(),claims);
        jwt.sign(new RSASSASigner(signingKey)); return jwt.serialize();
    }
    int get(String path,String authorization) throws Exception {
        var request=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path))
            .header("Authorization",authorization).GET().build();
        return HttpClient.newHttpClient().send(request,HttpResponse.BodyHandlers.ofString()).statusCode();
    }
    @Test void validatesSignaturesExpiryIssuerAndRealmRoles() throws Exception {
        assertEquals(200,get("/api/v1/profiles","Bearer "+token(key,issuer,false,false)));
        assertEquals(403,get("/api/v1/admin/profiles","Bearer "+token(key,issuer,false,false)));
        assertEquals(200,get("/api/v1/admin/profiles","Bearer "+token(key,issuer,true,false)));
        assertEquals(401,get("/api/v1/profiles","Bearer "+token(key,"https://wrong-issuer.test",false,false)));
        assertEquals(401,get("/api/v1/profiles","Bearer "+token(key,issuer,false,true)));
        assertEquals(401,get("/api/v1/profiles","Bearer "+token(new RSAKeyGenerator(2048).generate(),issuer,true,false)));
        assertEquals(401,get("/api/v1/profiles","Basic "+Base64.getEncoder().encodeToString("admin:demo12345".getBytes(StandardCharsets.UTF_8))));
    }
}
