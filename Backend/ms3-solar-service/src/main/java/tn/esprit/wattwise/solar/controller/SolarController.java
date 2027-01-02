package tn.esprit.wattwise.solar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.wattwise.solar.dto.*;
import tn.esprit.wattwise.solar.model.InstallationStatus;
import tn.esprit.wattwise.solar.service.SolarService;

import java.net.URI;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** HTTP only: reads the request, calls the service, chooses the status code. No business rule here. */
@RestController
@RequestMapping("/api/v1/solar/installations")
@RequiredArgsConstructor
@Tag(name = "Solar", description = "Installations, daily production, energy balance and savings")
public class SolarController {

    private final SolarService solar;

    @Operation(summary = "Register an installation with its panels", description = "404 when the household is unknown")
    @PostMapping
    public ResponseEntity<InstallationResponse> create(@Valid @RequestBody InstallationRequest request) {
        InstallationResponse created = solar.create(request);
        return ResponseEntity.created(URI.create("/api/v1/solar/installations/" + created.id())).body(created);
    }

    @Operation(summary = "Installations of a household")
    @GetMapping
    public List<InstallationResponse> list(@RequestParam Long householdId) {
        return solar.listForHousehold(householdId);
    }

    @Operation(summary = "One installation")
    @GetMapping("/{id}")
    public InstallationResponse get(@PathVariable Long id) {
        return solar.get(id);
    }

    @Operation(summary = "Replace an installation and its panels")
    @PutMapping("/{id}")
    public InstallationResponse update(@PathVariable Long id, @Valid @RequestBody InstallationRequest request) {
        return solar.update(id, request);
    }

    @Operation(summary = "Change the status", description = "Only an ACTIVE installation accepts production")
    @PatchMapping("/{id}/status")
    public InstallationResponse changeStatus(@PathVariable Long id, @RequestParam InstallationStatus status) {
        return solar.changeStatus(id, status);
    }

    @Operation(summary = "Record the production of one day",
            description = "400 when self-consumed + exported is more than produced. 409 when the day is already recorded. "
                    + "Publishes SolarProductionRecorded")
    @PostMapping("/{id}/production")
    public ResponseEntity<ProductionResponse> record(@PathVariable Long id, @Valid @RequestBody ProductionRequest request) {
        ProductionResponse created = solar.recordProduction(id, request);
        return ResponseEntity.created(URI.create("/api/v1/solar/installations/" + id + "/production?from="
                + created.recordDate() + "&to=" + created.recordDate())).body(created);
    }

    @Operation(summary = "Production between two dates")
    @GetMapping("/{id}/production")
    public List<ProductionResponse> production(@PathVariable Long id,
                                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return solar.production(id, from, to);
    }

    @Operation(summary = "Energy balance of a month, e.g. month=2026-12")
    @GetMapping("/{id}/balance")
    public SolarEnergyBalance balance(@PathVariable Long id, @RequestParam YearMonth month) {
        return solar.balance(id, month);
    }

    @Operation(summary = "Money saved in a month, before tax",
            description = "Asks MS2 for the rate. If MS2 is down, tariffSource is LAST_KNOWN or DEFAULT instead of LIVE")
    @GetMapping("/{id}/savings")
    public SolarSavings savings(@PathVariable Long id, @RequestParam YearMonth month) {
        return solar.savings(id, month);
    }
}
