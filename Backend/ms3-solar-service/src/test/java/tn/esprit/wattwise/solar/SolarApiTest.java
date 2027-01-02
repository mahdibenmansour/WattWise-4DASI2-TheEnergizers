package tn.esprit.wattwise.solar;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tn.esprit.wattwise.solar.client.TariffClient;
import tn.esprit.wattwise.solar.client.TariffPlan;
import tn.esprit.wattwise.solar.messaging.HouseholdEventHandler;
import tn.esprit.wattwise.solar.messaging.OutboxEventRepository;
import tn.esprit.wattwise.solar.repository.*;
import tn.esprit.wattwise.solar.service.HouseholdSyncService;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** The whole service with an in-memory database. Only MS2 is replaced by a mock. */
@SpringBootTest
@AutoConfigureMockMvc
class SolarApiTest {

    private static final String URL = "/api/v1/solar/installations";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired HouseholdSyncService households;
    @Autowired HouseholdEventHandler eventHandler;
    @Autowired SolarInstallationRepository installations;
    @Autowired ProductionRecordRepository records;
    @Autowired HouseholdRefRepository householdRefs;
    @Autowired TariffSnapshotRepository snapshots;
    @Autowired OutboxEventRepository outbox;
    @MockitoBean TariffClient ms2;

    @BeforeEach
    void clean() {
        records.deleteAll();
        installations.deleteAll();
        householdRefs.deleteAll();
        snapshots.deleteAll();
        outbox.deleteAll();
        households.register(12L);
    }

    @Test
    void createsAnInstallationAndComputesItsCapacity() throws Exception {
        create(12).andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.totalCapacityKWp").value(3.6)) // 8 x 450 W
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void refusesAnUnknownHouseholdAndAnInvalidBody() throws Exception {
        create(999).andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("HOUSEHOLD_NOT_FOUND"));
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.name").exists());
        mvc.perform(get(URL + "/999")).andExpect(status().isNotFound());
    }

    @Test
    void recordsProductionAndStoresItsEvent() throws Exception {
        long id = newInstallation();
        produce(id, "2026-12-01", 20, 12, 8).andExpect(status().isCreated());

        var event = mapper.readTree(outbox.findAll().get(0).getBody());
        assertThat(event.path("eventType").asText()).isEqualTo("SolarProductionRecorded");
        assertThat(event.path("source").asText()).isEqualTo("ms3-solar-service");
        assertThat(event.path("payload").path("householdId").asLong()).isEqualTo(12);
        assertThat(event.path("payload").path("recordDate").asText()).isEqualTo("2026-12-01");
    }

    @Test
    void refusesImpossibleProductionWithoutStoringAnEvent() throws Exception {
        long id = newInstallation();
        produce(id, "2026-12-01", 20, 15, 8).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("ENERGY_MISMATCH"));
        produce(id, "2020-01-01", 20, 12, 8).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("DATE_BEFORE_INSTALLATION"));
        assertThat(outbox.count()).isZero();
    }

    @Test
    void refusesTheSameDayTwiceAndAnInactiveInstallation() throws Exception {
        long id = newInstallation();
        produce(id, "2026-12-01", 20, 12, 8).andExpect(status().isCreated());
        produce(id, "2026-12-01", 20, 12, 8).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("DAY_ALREADY_RECORDED"));
        mvc.perform(patch(URL + "/" + id + "/status").param("status", "INACTIVE")).andExpect(status().isOk());
        produce(id, "2026-12-02", 20, 12, 8).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INSTALLATION_NOT_ACTIVE"));
    }

    @Test
    void balanceCountsOnlyTheRequestedMonth() throws Exception {
        long id = newInstallation();
        produce(id, "2026-11-30", 50, 50, 0);
        produce(id, "2026-12-01", 20, 12, 8);
        produce(id, "2026-12-02", 10, 9, 1);
        mvc.perform(get(URL + "/" + id + "/balance").param("month", "2026-12")).andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value("2026-12"))
                .andExpect(jsonPath("$.recordedDays").value(2))
                .andExpect(jsonPath("$.totalProducedKWh").value(30.0))
                .andExpect(jsonPath("$.selfConsumptionRatePercent").value(70.0));
        mvc.perform(get(URL + "/" + id + "/balance").param("month", "2026-10")).andExpect(status().isOk())
                .andExpect(jsonPath("$.selfConsumptionRatePercent").value(0));
    }

    @Test
    void savingsUseTheLiveRateThenTheLastKnownOneWhenMs2IsDown() throws Exception {
        long id = newInstallation();
        produce(id, "2026-12-01", 20, 12, 8);
        when(ms2.current()).thenReturn(plan("0.2000"));
        savings(id).andExpect(jsonPath("$.tariffSource").value("LIVE"))
                .andExpect(jsonPath("$.avoidedCostTND").value(2.4))
                .andExpect(jsonPath("$.exportCreditTND").value(1.6))
                .andExpect(jsonPath("$.totalSavingsTND").value(4.0));

        when(ms2.current()).thenThrow(new RuntimeException("MS2 is down"));
        savings(id).andExpect(jsonPath("$.tariffSource").value("LAST_KNOWN"))
                .andExpect(jsonPath("$.totalSavingsTND").value(4.0));
    }

    @Test
    void savingsUseTheDefaultRateWhenMs2NeverAnswered() throws Exception {
        long id = newInstallation();
        when(ms2.current()).thenThrow(new RuntimeException("MS2 is down"));
        savings(id).andExpect(jsonPath("$.tariffSource").value("DEFAULT"))
                .andExpect(jsonPath("$.tariffRateTND").value(0.176));
    }

    @Test
    void householdEventsAreAppliedOnce() throws Exception {
        var registered = event("e-1", "MeterRegistered", 30);
        eventHandler.handle(registered);
        create(30).andExpect(status().isCreated());

        eventHandler.handle(event("e-2", "HouseholdDeleted", 30));
        assertThat(installations.findByHouseholdIdOrderById(30L)).isEmpty();

        eventHandler.handle(registered); // delivered a second time: must not bring the household back
        assertThat(householdRefs.existsById(30L)).isFalse();
    }

    @Test
    void deletingAHouseholdDeletesItsProduction() throws Exception {
        long id = newInstallation();
        produce(id, "2026-12-01", 20, 12, 8).andExpect(status().isCreated());
        eventHandler.handle(event("e-3", "HouseholdDeleted", 12));
        assertThat(records.count()).isZero();
        assertThat(installations.count()).isZero();
    }

    @Test
    void refusesAnEventWithoutHousehold() {
        assertThatThrownBy(() -> eventHandler.handle(mapper.readTree("{\"eventId\":\"e-4\",\"eventType\":\"HouseholdDeleted\"}")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private ResultActions create(long householdId) throws Exception {
        return mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"householdId": %d, "name": "Roof", "installationDate": "2025-06-01",
                 "panels": [{"brand": "Jinko", "panelType": "MONOCRYSTALLINE", "powerRatingW": 450, "quantity": 8}]}
                """.formatted(householdId)));
    }

    private long newInstallation() throws Exception {
        return mapper.readTree(create(12).andReturn().getResponse().getContentAsString()).path("id").asLong();
    }

    private ResultActions produce(long id, String date, int produced, int selfConsumed, int exported) throws Exception {
        return mvc.perform(post(URL + "/" + id + "/production").contentType(MediaType.APPLICATION_JSON).content("""
                {"recordDate": "%s", "producedKWh": %d, "selfConsumedKWh": %d, "exportedKWh": %d}
                """.formatted(date, produced, selfConsumed, exported)));
    }

    private ResultActions savings(long id) throws Exception {
        return mvc.perform(get(URL + "/" + id + "/savings").param("month", "2026-12")).andExpect(status().isOk());
    }

    private com.fasterxml.jackson.databind.JsonNode event(String id, String type, long householdId) throws Exception {
        return mapper.readTree("""
                {"eventId": "%s", "eventType": "%s", "payload": {"householdId": %d}}""".formatted(id, type, householdId));
    }

    private static TariffPlan plan(String price) {
        return new TariffPlan(1L, List.of(new TariffPlan.Tier(BigDecimal.ZERO, null, new BigDecimal(price))));
    }
}
