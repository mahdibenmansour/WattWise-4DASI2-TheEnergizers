package tn.esprit.wattwise.household.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.wattwise.household.dto.MeterRequest;
import tn.esprit.wattwise.household.dto.MeterResponse;
import tn.esprit.wattwise.household.dto.MeterUpdateRequest;
import tn.esprit.wattwise.household.service.MeterService;

import java.util.List;

/** Everything is under /households, the only MS1 path routed by the gateway. */
@RestController
@RequestMapping("/api/v1/households/{householdId}/meters")
@RequiredArgsConstructor
@Tag(name = "Electricity meters", description = "STEG meters of a household")
public class MeterController {

    private final MeterService meters;

    @Operation(summary = "Register a meter", description = "Publishes MeterRegistered. "
            + "404 unknown household, 409 meter number already registered")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MeterResponse register(@PathVariable Long householdId, @Valid @RequestBody MeterRequest request) {
        return meters.register(householdId, request);
    }

    @Operation(summary = "Meters of a household")
    @GetMapping
    public List<MeterResponse> list(@PathVariable Long householdId) {
        return meters.list(householdId);
    }

    @Operation(summary = "One meter")
    @GetMapping("/{meterId}")
    public MeterResponse get(@PathVariable Long householdId, @PathVariable Long meterId) {
        return meters.get(householdId, meterId);
    }

    @Operation(summary = "Update a meter", description = "The meter number cannot change. 409 when deactivated")
    @PutMapping("/{meterId}")
    public MeterResponse update(@PathVariable Long householdId, @PathVariable Long meterId,
                                @Valid @RequestBody MeterUpdateRequest request) {
        return meters.update(householdId, meterId, request);
    }

    @Operation(summary = "Deactivate a meter")
    @PatchMapping("/{meterId}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable Long householdId, @PathVariable Long meterId) {
        meters.deactivate(householdId, meterId);
    }
}
