package tn.wattwise.ms2.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.wattwise.ms2.dto.*;
import tn.wattwise.ms2.model.PeriodType;
import tn.wattwise.ms2.service.ConsumptionService;
import tn.wattwise.ms2.service.ForecastService;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

@RestController
@RequestMapping("/api/v1/consumption")
@RequiredArgsConstructor
@Tag(name = "Consumption", description = "Meter readings, measured consumption and forecast")
public class ConsumptionController {

    private final ConsumptionService consumption;
    private final ForecastService forecasts;

    @Operation(summary = "Record a meter reading", description = "Recomputes the consumption and publishes "
            + "ConsumptionCalculated. 403 meter of another household, 404 unknown meter, 409 date already read, "
            + "422 value lower than the previous reading")
    @PostMapping("/readings")
    @ResponseStatus(HttpStatus.CREATED)
    public ReadingResult recordReading(@Valid @RequestBody ReadingRequest request) {
        return consumption.recordReading(request);
    }

    @Operation(summary = "Readings of a household, newest first")
    @GetMapping("/readings/{householdId}")
    public PageResponse<ReadingResponse> readings(@PathVariable Long householdId,
                                                  @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate from,
                                                  @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate to,
                                                  @RequestParam(defaultValue = "0") @Min(0) int page,
                                                  @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return consumption.readings(householdId, from, to, page, size);
    }

    @Operation(summary = "Measured consumption per day or month, newest first")
    @GetMapping("/history/{householdId}")
    public PageResponse<ConsumptionResponse> history(@PathVariable Long householdId,
                                                     @RequestParam(defaultValue = "MONTHLY") PeriodType periodType,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate from,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate to,
                                                     @RequestParam(defaultValue = "0") @Min(0) int page,
                                                     @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return consumption.history(householdId, periodType, from, to, page, size);
    }

    @Operation(summary = "Compare a month with the previous one", description = "period looks like 2026-10")
    @GetMapping("/compare/{householdId}")
    public ComparisonResponse compare(@PathVariable Long householdId, @RequestParam YearMonth period) {
        return consumption.compare(householdId, period);
    }

    @Operation(summary = "Forecast next month's consumption and bill",
            description = "months = complete months used as history. 422 when there are not enough")
    @GetMapping("/forecast/{householdId}")
    public ForecastResponse forecast(@PathVariable Long householdId,
                                     @RequestParam(defaultValue = "3") @Min(3) @Max(24) int months) {
        return forecasts.forecast(householdId, months);
    }
}
