package tn.wattwise.ms2.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.wattwise.ms2.dto.ConsumptionSummary;
import tn.wattwise.ms2.service.ForecastService;

/** Called by other services through Eureka; the gateway has no route to /internal. */
@RestController
@RequestMapping("/internal/households")
@RequiredArgsConstructor
@Tag(name = "Internal", description = "For MS5 and MS4 only")
public class InternalConsumptionController {

    private final ForecastService forecasts;

    @Operation(summary = "Forecast, price per kWh and monthly average of a household")
    @GetMapping("/{householdId}/consumption-summary")
    public ConsumptionSummary summary(@PathVariable Long householdId,
                                      @RequestParam(defaultValue = "3") @Min(3) @Max(24) int months) {
        return forecasts.summary(householdId, months);
    }
}
