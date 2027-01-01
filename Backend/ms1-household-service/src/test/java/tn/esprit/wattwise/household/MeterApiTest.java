package tn.esprit.wattwise.household;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.wattwise.household.messaging.OutboxEventRepository;
import tn.esprit.wattwise.household.model.Household;
import tn.esprit.wattwise.household.repository.HouseholdRepository;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The meter API, from HTTP to the database (H2). Each test is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MeterApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired HouseholdRepository households;
    @Autowired OutboxEventRepository outbox;

    private long home;
    private long otherHome;

    @BeforeEach
    void twoHouseholds() {
        home = household("A");
        otherHome = household("B");
    }

    @Test
    void registeringAMeterQueuesTheEventForMs2() throws Exception {
        long id = register(home, "0123456");
        mvc.perform(get(url(home, id))).andExpect(status().isOk())
                .andExpect(jsonPath("$.meterNumber").value("0123456"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        var waiting = outbox.findTop100ByPublishedAtIsNullOrderByIdAsc();
        assertThat(waiting).hasSize(1);
        assertThat(waiting.get(0).getRoutingKey()).isEqualTo("meter.registered");
        JsonNode event = mapper.readTree(waiting.get(0).getBody());
        assertThat(event.path("eventType").asText()).isEqualTo("MeterRegistered");
        assertThat(event.path("eventId").asText()).isNotBlank();
        assertThat(event.path("payload").path("householdId").asLong()).isEqualTo(home);
        assertThat(event.path("payload").path("meterId").asLong()).isEqualTo(id);
    }

    @Test
    void meterNumberIsUniqueOnThePlatform() throws Exception {
        register(home, "0123456");
        send(post(url(otherHome)), meter("0123456")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("METER_ALREADY_EXISTS"));
        assertThat(outbox.count()).isEqualTo(1);
    }

    @Test
    void invalidRequestsAreRefused() throws Exception {
        send(post(url(home)), "{\"meterNumber\":\"\",\"meterType\":\"SINGLE_PHASE\",\"subscribedPower\":-1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.meterNumber").exists())
                .andExpect(jsonPath("$.errors.subscribedPower").exists());
        send(post(url(home)), meter("1").replace("SINGLE_PHASE", "NUCLEAR")).andExpect(status().isBadRequest());
        send(post(url(999999)), meter("1")).andExpect(status().isNotFound());
        mvc.perform(get(url(999999))).andExpect(status().isNotFound());
    }

    @Test
    void aHouseholdOnlySeesItsOwnMeters() throws Exception {
        long id = register(home, "0123456");
        mvc.perform(get(url(home))).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(url(otherHome))).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(url(otherHome, id))).andExpect(status().isNotFound());
        mvc.perform(patch(url(otherHome, id) + "/deactivate")).andExpect(status().isNotFound());
    }

    @Test
    void updateThenDeactivate() throws Exception {
        long id = register(home, "0123456");
        String change = "{\"meterType\":\"THREE_PHASE\",\"subscribedPower\":9}";
        send(put(url(home, id)), change).andExpect(status().isOk())
                .andExpect(jsonPath("$.meterType").value("THREE_PHASE"))
                .andExpect(jsonPath("$.meterNumber").value("0123456"));
        mvc.perform(patch(url(home, id) + "/deactivate")).andExpect(status().isNoContent());
        mvc.perform(patch(url(home, id) + "/deactivate")).andExpect(status().isNoContent());
        mvc.perform(get(url(home, id))).andExpect(jsonPath("$.status").value("INACTIVE"));
        send(put(url(home, id)), change).andExpect(status().isConflict());
    }

    private long household(String name) {
        Household h = new Household();
        h.setName(name);
        h.setCreatedAt(LocalDateTime.now());
        return households.save(h).getId();
    }

    private long register(long householdId, String number) throws Exception {
        String body = send(post(url(householdId)), meter(number)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).path("id").asLong();
    }

    private static String meter(String number) {
        return "{\"meterNumber\":\"%s\",\"meterType\":\"SINGLE_PHASE\",\"subscribedPower\":6}".formatted(number);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String url(long householdId) {
        return "/api/v1/households/" + householdId + "/meters";
    }

    private static String url(long householdId, long meterId) {
        return url(householdId) + "/" + meterId;
    }
}
