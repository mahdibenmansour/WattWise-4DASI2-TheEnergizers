package tn.wattwise.marketplace;

import com.fasterxml.jackson.databind.*;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

/** Runs actual HTTP requests against the application and a disposable real PostgreSQL database. */
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
class MarketplaceIntegrationTest {
    static final EmbeddedPostgres postgres;
    static {
        try { postgres=EmbeddedPostgres.builder().start(); }
        catch(Exception e) { throw new ExceptionInInitializerError(e); }
    }
    @DynamicPropertySource static void database(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", () -> postgres.getJdbcUrl("postgres","postgres"));
        properties.add("spring.datasource.username", () -> "postgres");
        properties.add("spring.datasource.password", () -> "");
        properties.add("LOCAL_DEMO_PASSWORD", () -> "demo12345");
    }
    @LocalServerPort int port;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;
    final HttpClient http=HttpClient.newBuilder().followRedirects(HttpClient.Redirect.ALWAYS).build();

    @BeforeEach void reset() {
        db.execute("TRUNCATE professional_profile,service_category RESTART IDENTITY CASCADE");
    }
    @AfterAll static void stop() throws Exception { postgres.close(); }
    JsonNode call(String user,String method,String path,Object body,int... statuses) throws Exception {
        var builder=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path));
        if(user!=null) builder.header("Authorization","Basic "+Base64.getEncoder().encodeToString((user+":demo12345").getBytes(StandardCharsets.UTF_8)));
        builder.header("Content-Type","application/json");
        var payload=body==null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body));
        var response=http.send(builder.method(method,payload).build(),HttpResponse.BodyHandlers.ofString());
        assertTrue(java.util.Arrays.stream(statuses).anyMatch(s -> s==response.statusCode()),method+" "+path+" -> "+response.statusCode()+" "+response.body());
        if(response.body().isBlank() || !response.headers().firstValue("Content-Type").orElse("").contains("json")) return json.nullNode();
        return json.readTree(response.body());
    }
    Map<String,Object> profile(long category) {
        return new HashMap<>(Map.of("name","Tunis Electrician","type","ELECTRICIAN","description","Electrical repairs and solar wiring",
            "phone","+216 20123456","city","Tunis","governorate","Tunis","latitude",36.8,"longitude",10.18,"serviceRadiusKm",25,"categoryIds",List.of(category)));
    }
    long category() throws Exception {
        return call("admin","POST","/api/v1/categories",Map.of("name","Electrical repairs","description","Repairs and installation"),201).get("categoryId").asLong();
    }
    long create(long category) throws Exception {
        return call("professional","POST","/api/v1/profiles",profile(category),201).path("profile").path("profileId").asLong();
    }
    void approve(long id) throws Exception {
        call("admin","POST","/api/v1/admin/profiles/"+id+"/verifications",Map.of("decision","APPROVED","reason","Documents checked"),201);
    }
    long conversation(long profile) throws Exception {
        return call("customer","POST","/api/v1/swipes",Map.of("profileId",profile,"direction","RIGHT"),201).path("conversation").path("conversationId").asLong();
    }

    @Test void completeCustomerJourneyAndAuthorization() throws Exception {
        assertEquals("Hello from Marketplace",call(null,"GET","/api/v1/hello",null,200).path("message").asText());
        call(null,"GET","/api/v1/profiles",null,401);
        call("customer","POST","/api/v1/categories",Map.of("name","X","description","Y"),403);
        long category=category(), profile=create(category);
        call("customer","GET","/api/v1/profiles/"+profile,null,404);
        assertEquals(0,call("customer","GET","/api/v1/profiles",null,200).path("items").size());
        call("customer","POST","/api/v1/admin/profiles/"+profile+"/verifications",Map.of("decision","APPROVED","reason","Fake"),403);
        call("customer","PUT","/api/v1/profiles/"+profile,profile(category),403);
        call("customer","POST","/api/v1/swipes",Map.of("profileId",profile,"direction","RIGHT"),409);
        var photo=call("professional","POST","/api/v1/profiles/"+profile+"/photos",Map.of("imageUrl","https://example.com/work.jpg","position",0),201);
        approve(profile);
        assertEquals(1,call("customer","GET","/api/v1/profiles?city=Tunis&categoryId="+category+"&type=ELECTRICIAN&q=solar",null,200).path("items").size());
        assertEquals(0,call("customer","GET","/api/v1/profiles?city=Sfax",null,200).path("items").size());
        assertEquals(1,call("customer","GET","/api/v1/profiles/"+profile,null,200).path("photos").size());
        call("professional","POST","/api/v1/swipes",Map.of("profileId",profile,"direction","RIGHT"),400);
        assertTrue(call("customer","POST","/api/v1/swipes",Map.of("profileId",profile,"direction","LEFT"),201).path("conversation").isNull());
        long conversation=conversation(profile);
        assertEquals(conversation,conversation(profile));
        assertEquals(1,call("customer","GET","/api/v1/conversations",null,200).path("items").size());
        String base="/api/v1/conversations/"+conversation;
        call("customer2","GET",base,null,403);
        call("admin","GET",base+"/messages",null,403);
        call("customer2","POST",base+"/messages",Map.of("content","Intrusion"),403);
        var message=call("customer","POST",base+"/messages",Map.of("content","Can you repair my wiring?"),201);
        String read=base+"/messages/"+message.path("messageId").asLong()+"/read";
        call("customer","PATCH",read,null,403);
        var readTime=call("professional","PATCH",read,null,200).path("readAt");
        assertFalse(readTime.isNull());
        assertEquals(readTime,call("professional","PATCH",read,null,200).path("readAt"));
        call("professional","POST",base+"/messages",Map.of("content","Yes, please send details"),201);
        assertEquals(2,call("customer","GET",base+"/messages",null,200).path("items").size());
        call("professional","PATCH",base+"/status",Map.of("status","CLOSED"),200);
        call("customer","POST",base+"/messages",Map.of("content","Hello"),409);
        assertEquals(conversation,conversation(profile));
        call("professional","PATCH",base+"/status",Map.of("status","BLOCKED"),200);
        call("customer","POST","/api/v1/swipes",Map.of("profileId",profile,"direction","RIGHT"),409);
        call("customer","PATCH",base+"/status",Map.of("status","ACTIVE"),403);
        call("customer","POST",base+"/messages",Map.of("content","Hello"),409);
        call("professional","PATCH",base+"/status",Map.of("status","ACTIVE"),200);
        call("professional","POST",base+"/reviews",Map.of("rating",5,"comment","My own review"),403);
        call("customer2","POST",base+"/reviews",Map.of("rating",5,"comment","Fake"),403);
        long review=call("customer","POST",base+"/reviews",Map.of("rating",5,"comment","Great service"),201).path("reviewId").asLong();
        call("customer","POST",base+"/reviews",Map.of("rating",4,"comment","Duplicate"),409);
        call("customer2","PUT","/api/v1/reviews/"+review,Map.of("rating",1,"comment","Fake"),403);
        call("customer","PUT","/api/v1/reviews/"+review,Map.of("rating",4,"comment","Updated review"),200);
        assertEquals(4.0,call("customer","GET","/api/v1/profiles/"+profile+"/reputation",null,200).path("averageRating").asDouble());
        assertEquals(1,call("customer","GET","/api/v1/profiles/"+profile+"/reviews",null,200).path("items").size());
        call("customer","DELETE","/api/v1/reviews/"+review,null,204);
        assertEquals(0,call("customer","GET","/api/v1/profiles/"+profile+"/reputation",null,200).path("reviewCount").asInt());
        call("professional","DELETE","/api/v1/profiles/"+profile+"/photos/"+photo.path("photoId").asLong(),null,204);
        call("customer","GET","/api/v1/profiles/"+profile,null,404); // photo edits require moderation again
        approve(profile);
        call("professional","DELETE","/api/v1/profiles/"+profile,null,204);
        call("customer","GET","/api/v1/profiles/"+profile,null,404);
        call("customer","POST",base+"/messages",Map.of("content","Hello"),409);
        assertEquals(2,call("customer","GET",base+"/messages",null,200).path("items").size()); // history retained
    }

    @Test void validationModerationAndPagination() throws Exception {
        long category=category();
        call("admin","POST","/api/v1/categories",Map.of("name","electrical repairs","description","Duplicate"),409);
        var invalid=profile(category); invalid.put("latitude",100);
        call("professional","POST","/api/v1/profiles",invalid,400);
        invalid=profile(category); invalid.put("ownerUserId","someone-else");
        call("professional","POST","/api/v1/profiles",invalid,400);
        invalid=profile(category); invalid.put("categoryIds",List.of(999));
        call("professional","POST","/api/v1/profiles",invalid,404);
        assertEquals(0,db.queryForObject("SELECT count(*) FROM professional_profile",Integer.class)); // transaction rolled back
        long profile=create(category);
        call("admin","DELETE","/api/v1/categories/"+category,null,409);
        call("professional","POST","/api/v1/profiles/"+profile+"/photos",Map.of("imageUrl","javascript:alert(1)","position",0),400);
        call("professional","POST","/api/v1/profiles/"+profile+"/photos",Map.of("imageUrl","https://example.com/a.jpg","position",0),201);
        call("professional","POST","/api/v1/profiles/"+profile+"/photos",Map.of("imageUrl","https://example.com/b.jpg","position",0),409);
        call("admin","POST","/api/v1/admin/profiles/"+profile+"/verifications",Map.of("decision","PENDING","reason","No decision"),400);
        call("admin","POST","/api/v1/admin/profiles/"+profile+"/verifications",Map.of("decision","REJECTED","reason","Missing evidence"),201);
        assertEquals(1,call("admin","GET","/api/v1/admin/profiles?status=REJECTED",null,200).path("items").size());
        call("professional","PUT","/api/v1/profiles/"+profile,profile(category),200);
        approve(profile);
        call("admin","POST","/api/v1/admin/profiles/"+profile+"/verifications",Map.of("decision","SUSPENDED","reason","Complaint"),201);
        assertEquals("SUSPENDED",call("professional","PUT","/api/v1/profiles/"+profile,profile(category),200).path("profile").path("status").asText());
        assertEquals(3,call("professional","GET","/api/v1/profiles/"+profile+"/verification-history",null,200).path("items").size());
        call("customer","GET","/api/v1/profiles/"+profile+"/verification-history",null,403);
        approve(profile);
        long conversation=conversation(profile);
        call("customer","POST","/api/v1/conversations/"+conversation+"/reviews",Map.of("rating",6,"comment","Invalid"),400);
        call("customer","POST","/api/v1/conversations/"+conversation+"/messages",Map.of("content","   "),400);
        call("customer","GET","/api/v1/profiles?page=-1",null,400);
        call("customer","GET","/api/v1/profiles?size=101",null,400);
        assertEquals(0,call("customer","GET","/api/v1/profiles?page=1&size=1",null,200).path("items").size());
        call("customer","GET","/api/v1/profiles?type=INVALID",null,400);
        call("customer","GET","/api/v1/profiles/99999",null,404);
    }

    @Test void concurrentRightSwipesAndReviewsRespectDatabaseUniqueness() throws Exception {
        long profile=create(category()); approve(profile);
        var executor=Executors.newFixedThreadPool(4);
        try {
            List<Callable<Long>> jobs=new ArrayList<>();
            for(int i=0;i<4;i++) jobs.add(() -> conversation(profile));
            var results=executor.invokeAll(jobs);
            long id=results.get(0).get();
            for(var result:results) assertEquals(id,result.get());
            assertEquals(1,db.queryForObject("SELECT count(*) FROM conversation",Integer.class));
            assertEquals(4,db.queryForObject("SELECT count(*) FROM swipe",Integer.class));
            List<Callable<Boolean>> reviews=new ArrayList<>();
            for(int i=0;i<4;i++) reviews.add(() -> call("customer","POST","/api/v1/conversations/"+id+"/reviews",
                Map.of("rating",5,"comment","Concurrent review"),201,409).has("reviewId"));
            int created=0;
            for(var result:executor.invokeAll(reviews)) if(result.get()) created++;
            assertEquals(1,created);
            assertEquals(1,db.queryForObject("SELECT count(*) FROM review",Integer.class));
        } finally { executor.shutdownNow(); }
    }

    @Test void openApiAndSwaggerAreUsable() throws Exception {
        call(null,"GET","/docs",null,200);
        call(null,"GET","/swagger-ui/swagger-ui-bundle.js",null,200);
        var spec=call(null,"GET","/docs-json",null,200);
        assertTrue(spec.path("paths").has("/api/v1/hello"));
        assertTrue(spec.path("paths").has("/api/v1/profiles"));
        assertTrue(spec.path("paths").has("/api/v1/conversations/{id}/messages"));
        assertEquals("basic",spec.path("components").path("securitySchemes").path("identity").path("scheme").asText());
        assertEquals("/docs-json",call(null,"GET","/docs-json/swagger-config",null,200).path("url").asText());
    }
}
