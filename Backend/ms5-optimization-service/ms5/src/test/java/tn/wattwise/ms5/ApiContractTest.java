package tn.wattwise.ms5;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tn.wattwise.ms5.client.ConsumptionClient;
import tn.wattwise.ms5.client.ConsumptionSummary;
import tn.wattwise.ms5.model.*;
import tn.wattwise.ms5.repository.*;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Checks status codes and bodies. Repositories and MS2 are mocked, so no database is needed. */
@SpringBootTest(properties = "spring.data.mongodb.auto-index-creation=false")
@AutoConfigureMockMvc
class ApiContractTest {

    @Autowired MockMvc mvc;
    @MockBean ConsumptionClient ms2;
    @MockBean SimulationRepository simulations;
    @MockBean ForecastCacheRepository cache;
    @MockBean ConsumptionSnapshotRepository snapshots;
    @MockBean ApplianceRefRepository appliances;
    @MockBean SolarSnapshotRepository solar;
    @MockBean RecommendationRepository recommendations;
    @MockBean PlanRepository plans;

    private static final String SIMULATION =
            "{\"householdId\":\"12\",\"scenario\":\"AC at 26 degrees\",\"reductionPercent\":10}";

    @Test
    void helloAndOpenApiAnswer() throws Exception {
        mvc.perform(get("/api/v1/hello")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void simulationReturns201WithLocation() throws Exception {
        when(ms2.summary("12")).thenReturn(new ConsumptionSummary(400, 0.25));
        when(simulations.save(any())).thenAnswer(i -> {
            SavingsSimulation s = i.getArgument(0);
            s.setId("s1");
            return s;
        });
        mvc.perform(post("/api/v1/assistant/simulations").contentType(MediaType.APPLICATION_JSON).content(SIMULATION))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/assistant/simulations/s1"))
                .andExpect(jsonPath("$.projectedKwh").value(360.0))
                .andExpect(jsonPath("$.estimatedSavingsTnd").value(10.0))
                .andExpect(jsonPath("$.forecastSource").value("LIVE"));
    }

    @Test
    void simulationUsesCacheWhenMs2IsDown() throws Exception {
        when(ms2.summary("12")).thenThrow(new RuntimeException("down"));
        when(cache.findById("12")).thenReturn(Optional.of(new ForecastCache("12", 300, 0.2, null)));
        when(simulations.save(any())).thenAnswer(i -> i.getArgument(0));
        mvc.perform(post("/api/v1/assistant/simulations").contentType(MediaType.APPLICATION_JSON).content(SIMULATION))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.forecastSource").value("CACHED"));
    }

    @Test
    void simulationReturns503WithNothingToFallBackOn() throws Exception {
        when(ms2.summary("12")).thenThrow(new RuntimeException("down"));
        mvc.perform(post("/api/v1/assistant/simulations").contentType(MediaType.APPLICATION_JSON).content(SIMULATION))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void invalidBodyReturns400() throws Exception {
        mvc.perform(post("/api/v1/assistant/plans").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test
    void unknownHouseholdReturns404() throws Exception {
        mvc.perform(get("/api/v1/assistant/recommendations/999")).andExpect(status().isNotFound());
    }

    @Test
    void closedRecommendationReturns409() throws Exception {
        when(recommendations.findByIdAndHouseholdId("r1", "12")).thenReturn(Optional.of(
                EnergyRecommendation.builder().id("r1").householdId("12")
                        .status(RecommendationStatus.DISMISSED).build()));
        mvc.perform(patch("/api/v1/assistant/recommendations/12/r1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACCEPTED\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void deletingAPlanReturns204() throws Exception {
        when(plans.findById("p1")).thenReturn(Optional.of(EnergySavingPlan.builder().id("p1").build()));
        mvc.perform(delete("/api/v1/assistant/plans/p1")).andExpect(status().isNoContent());
    }
}
