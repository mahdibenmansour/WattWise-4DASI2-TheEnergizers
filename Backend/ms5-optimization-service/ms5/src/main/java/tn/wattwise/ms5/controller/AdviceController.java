package tn.wattwise.ms5.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.wattwise.ms5.dto.AnomalyUpdate;
import tn.wattwise.ms5.dto.RecommendationUpdate;
import tn.wattwise.ms5.model.AnomalyStatus;
import tn.wattwise.ms5.model.ConsumptionAnomaly;
import tn.wattwise.ms5.model.EnergyRecommendation;
import tn.wattwise.ms5.service.AdviceService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/assistant")
@RequiredArgsConstructor
@Tag(name = "Analysis and recommendations")
public class AdviceController {

    private final AdviceService service;

    @Operation(summary = "Anomalies detected for a household")
    @GetMapping("/analysis/{householdId}")
    public List<ConsumptionAnomaly> analysis(@PathVariable String householdId,
                                             @RequestParam(required = false) AnomalyStatus status) {
        return service.anomalies(householdId, status);
    }

    @Operation(summary = "Resolve an anomaly")
    @PatchMapping("/analysis/{householdId}/{anomalyId}")
    public ConsumptionAnomaly updateAnomaly(@PathVariable String householdId, @PathVariable String anomalyId,
                                            @Valid @RequestBody AnomalyUpdate update) {
        return service.updateAnomaly(householdId, anomalyId, update.status());
    }

    @Operation(summary = "Recommendations of a household")
    @GetMapping("/recommendations/{householdId}")
    public List<EnergyRecommendation> recommendations(@PathVariable String householdId) {
        return service.recommendations(householdId);
    }

    @Operation(summary = "One recommendation (used by the marketplace)")
    @GetMapping("/recommendations/{householdId}/{recommendationId}")
    public EnergyRecommendation recommendation(@PathVariable String householdId,
                                               @PathVariable String recommendationId) {
        return service.recommendation(householdId, recommendationId);
    }

    @Operation(summary = "Mark a recommendation viewed, accepted or dismissed")
    @PatchMapping("/recommendations/{householdId}/{recommendationId}")
    public EnergyRecommendation updateRecommendation(@PathVariable String householdId,
                                                     @PathVariable String recommendationId,
                                                     @Valid @RequestBody RecommendationUpdate update) {
        return service.updateRecommendation(householdId, recommendationId, update.status());
    }
}
