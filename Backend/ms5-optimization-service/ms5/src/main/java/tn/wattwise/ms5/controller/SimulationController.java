package tn.wattwise.ms5.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.wattwise.ms5.dto.SimulationRequest;
import tn.wattwise.ms5.model.SavingsSimulation;
import tn.wattwise.ms5.service.SimulationService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/assistant/simulations")
@RequiredArgsConstructor
@Tag(name = "Savings simulations")
public class SimulationController {

    private final SimulationService service;

    @Operation(summary = "Run a savings simulation (calls MS2)")
    @PostMapping
    public ResponseEntity<SavingsSimulation> create(@Valid @RequestBody SimulationRequest request) {
        SavingsSimulation created = service.simulate(request);
        return ResponseEntity.created(URI.create("/api/v1/assistant/simulations/" + created.getId())).body(created);
    }

    @Operation(summary = "Past simulations of a household")
    @GetMapping
    public List<SavingsSimulation> list(@RequestParam String householdId) {
        return service.list(householdId);
    }
}
