package tn.wattwise.ms2;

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
import org.springframework.transaction.annotation.Transactional;
import tn.wattwise.ms2.config.OfficialTariff;
import tn.wattwise.ms2.messaging.HouseholdEventHandler;
import tn.wattwise.ms2.messaging.OutboxEventRepository;
import tn.wattwise.ms2.repository.*;
import tn.wattwise.ms2.service.TariffService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The API contract, from HTTP to the database (H2). Each test is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired HouseholdEventHandler events;
    @Autowired OutboxEventRepository outbox;
    @Autowired MeterRefRepository meterRefs;
    @Autowired MeterReadingRepository readings;
    @Autowired ConsumptionRecordRepository records;
    @Autowired BillEstimateRepository bills;
    @Autowired TariffPlanRepository plans;
    @Autowired TariffService tariffs;
    @Autowired ConsumptionForecastRepository forecasts;

    @BeforeEach
    void meterIsRegisteredByMs1() throws Exception {
        event("e-meter", "MeterRegistered", "{\"householdId\":12,\"meterId\":3}");
    }

    @Test
    void readingCreatesConsumptionAndQueuesTheEvent() throws Exception {
        read("1000", "2025-09-30").andExpect(status().isCreated())
                .andExpect(jsonPath("$.updatedConsumption").isEmpty());
        read("1412.5", "2025-10-31").andExpect(status().isCreated())
                .andExpect(jsonPath("$.updatedConsumption[0].consumedKWh").value(412.5));

        var waiting = outbox.findTop100ByPublishedAtIsNullOrderByIdAsc();
        assertThat(waiting).hasSize(1);
        assertThat(waiting.get(0).getRoutingKey()).isEqualTo("consumption.calculated");
        JsonNode envelope = mapper.readTree(waiting.get(0).getBody());
        assertThat(envelope.path("eventType").asText()).isEqualTo("ConsumptionCalculated");
        assertThat(envelope.path("version").asInt()).isEqualTo(1);
        assertThat(envelope.path("payload").path("householdId").asLong()).isEqualTo(12);
        assertThat(envelope.path("payload").path("periodStart").asText()).isEqualTo("2025-10-01");
        assertThat(envelope.path("payload").path("periodEnd").asText()).isEqualTo("2025-10-31");
        assertThat(envelope.path("payload").path("consumedKWh").decimalValue()).isEqualByComparingTo("412.5");
    }

    @Test
    void invalidReadingsAreRefused() throws Exception {
        read("1000", "2025-09-30").andExpect(status().isCreated());
        read("1000", "2025-09-30").andExpect(status().isConflict());
        read("999", "2025-10-01").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("READING_LOWER_THAN_PREVIOUS"));
        read("1001", "2025-09-29").andExpect(status().isUnprocessableEntity());
        read("-1", "2025-10-02").andExpect(status().isBadRequest());
        read("1200", "2999-01-01").andExpect(status().isBadRequest());
        reading(99, 3, "1200", "2025-10-02").andExpect(status().isForbidden());
        reading(12, 77, "1200", "2025-10-02").andExpect(status().isNotFound());
    }

    @Test
    void addingAnOldReadingCorrectsTheMonthInsteadOfDuplicatingIt() throws Exception {
        read("0", "2025-08-31");
        read("610", "2025-10-31"); // 10 kWh per day
        read("100", "2025-09-30"); // in fact September was low
        mvc.perform(get("/api/v1/consumption/history/12")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].consumedKWh").value(510.0))
                .andExpect(jsonPath("$.content[1].consumedKWh").value(100.0));
    }

    @Test
    void comparesTwoMonths() throws Exception {
        sixMonths();
        mvc.perform(get("/api/v1/consumption/compare/12?period=2025-06")).andExpect(status().isOk())
                .andExpect(jsonPath("$.consumedKWh").value(350.0))
                .andExpect(jsonPath("$.previousKWh").value(280.0))
                .andExpect(jsonPath("$.changePercent").value(25.0));
        mvc.perform(get("/api/v1/consumption/compare/12?period=2024-01")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/consumption/compare/12?period=june")).andExpect(status().isBadRequest());
    }

    @Test
    void billNeedsATariff() throws Exception {
        sixMonths();
        Long june = records.findAll().stream()
                .filter(r -> r.getPeriodEnd().toString().equals("2025-06-30")).findFirst().orElseThrow().getId();
        bill(june).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.error").value("NO_ACTIVE_TARIFF"));
        tariff("2020-01-01", null).andExpect(status().isCreated());
        bill(june).andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(86.275))
                .andExpect(jsonPath("$.tiers.length()").value(3));
        bill(999999L).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/bills/12")).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void onlyOneTariffPerDate() throws Exception {
        mvc.perform(get("/api/v1/tariffs/current")).andExpect(status().isNotFound());
        tariff("2020-01-01", null).andExpect(status().isCreated());
        tariff("2019-01-01", "2020-06-30").andExpect(status().isConflict());
        tariff("2024-01-01", null).andExpect(status().isCreated()); // replaces the open-ended plan
        mvc.perform(get("/api/v1/tariffs/current")).andExpect(jsonPath("$.effectiveFrom").value("2024-01-01"));
        json("/api/v1/tariffs", """
                {"name":"hole","fixedFee":1,"taxRate":0.1,"effectiveFrom":"2010-01-01","effectiveTo":"2010-02-01",
                 "tiers":[{"minKWh":0,"maxKWh":50,"pricePerKWh":0.1},{"minKWh":60,"pricePerKWh":0.2}]}""")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("INVALID_TIERS"));
    }

    @Test
    void officialTariffReplacesTheOldExampleButNotAnotherPlan() throws Exception {
        var loader = new OfficialTariff(plans, tariffs, mapper);
        json("/api/v1/tariffs", """
                {"name":"Example residential tariff","fixedFee":5,"taxRate":0.19,"effectiveFrom":"2020-01-01",
                 "tiers":[{"minKWh":0,"pricePerKWh":0.1}]}""").andExpect(status().isCreated())
                .andExpect(jsonPath("$.pricingMode").value("PROGRESSIVE"));
        loader.run();
        loader.run(); // next start: nothing to do
        assertThat(plans.count()).isEqualTo(2);
        mvc.perform(get("/api/v1/tariffs/current")).andExpect(jsonPath("$.effectiveFrom").value("2022-05-01"))
                .andExpect(jsonPath("$.pricingMode").value("WHOLE_CONSUMPTION"))
                .andExpect(jsonPath("$.tiers.length()").value(6))
                .andExpect(jsonPath("$.tiers[4].energyTaxRate").value(0.13));
    }

    @Test
    void forecastAndSummaryForMs5() throws Exception {
        read("0", "2025-01-31");
        mvc.perform(get("/api/v1/consumption/forecast/12")).andExpect(status().isUnprocessableEntity());
        read("300", "2025-02-28");
        read("610", "2025-03-31");
        read("930", "2025-04-30"); // 300, 310, 320 -> average 310, trend 330 -> 320
        mvc.perform(get("/api/v1/consumption/forecast/12")).andExpect(status().isOk())
                .andExpect(jsonPath("$.predictedKWh").value(320.0))
                .andExpect(jsonPath("$.predictedBill").isEmpty())
                .andExpect(jsonPath("$.meters[0].period").value("2025-05"));
        tariff("2020-01-01", null);
        mvc.perform(get("/internal/households/12/consumption-summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$.forecastKwh").value(320.0))
                .andExpect(jsonPath("$.tariffTndPerKwh").value(0.35))
                .andExpect(jsonPath("$.averageMonthlyKwh").value(310.0));
        assertThat(forecasts.count()).isEqualTo(1);
        mvc.perform(get("/api/v1/consumption/forecast/99")).andExpect(status().isNotFound());
    }

    @Test
    void householdDeletedRemovesItsDataOnce() throws Exception {
        sixMonths();
        tariff("2020-01-01", null);
        bill(records.findAll().get(0).getId()).andExpect(status().isCreated());
        mvc.perform(get("/api/v1/consumption/forecast/12")).andExpect(status().isOk());

        event("e-deleted", "HouseholdDeleted", "{\"householdId\":12}");
        assertThat(bills.count() + forecasts.count() + records.count() + readings.count() + meterRefs.count()).isZero();

        event("e-meter", "MeterRegistered", "{\"householdId\":12,\"meterId\":3}"); // same eventId: ignored
        assertThat(meterRefs.count()).isZero();
    }

    private void sixMonths() throws Exception {
        read("0", "2024-12-31");
        read("300", "2025-01-31");
        read("600", "2025-02-28");
        read("900", "2025-03-31");
        read("1200", "2025-04-30");
        read("1480", "2025-05-31");
        read("1830", "2025-06-30");
    }

    private ResultActions read(String value, String date) throws Exception {
        return reading(12, 3, value, date);
    }

    private ResultActions reading(long household, long meter, String value, String date) throws Exception {
        return json("/api/v1/consumption/readings",
                "{\"householdId\":%d,\"meterId\":%d,\"readingValueKWh\":%s,\"readingDate\":\"%s\"}".formatted(household, meter, value, date));
    }

    private ResultActions bill(Long recordId) throws Exception {
        return json("/api/v1/bills/estimates", "{\"consumptionRecordId\":" + recordId + "}");
    }

    private ResultActions tariff(String from, String to) throws Exception {
        return json("/api/v1/tariffs", """
                {"name":"test","fixedFee":5,"taxRate":0.19,"effectiveFrom":"%s","effectiveTo":%s,
                 "tiers":[{"minKWh":0,"maxKWh":100,"pricePerKWh":0.1},{"minKWh":100,"maxKWh":300,"pricePerKWh":0.2},
                          {"minKWh":300,"pricePerKWh":0.35}]}""".formatted(from, to == null ? "null" : "\"" + to + "\""));
    }

    private ResultActions json(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private void event(String id, String type, String payload) throws Exception {
        events.handle(mapper.readTree("{\"eventId\":\"%s\",\"eventType\":\"%s\",\"version\":1,\"payload\":%s}".formatted(id, type, payload)));
    }
}
