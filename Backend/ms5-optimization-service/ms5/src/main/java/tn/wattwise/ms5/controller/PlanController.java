package tn.wattwise.ms5.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.wattwise.ms5.dto.ActionUpdate;
import tn.wattwise.ms5.dto.PlanRequest;
import tn.wattwise.ms5.dto.PlanUpdate;
import tn.wattwise.ms5.model.EnergySavingPlan;
import tn.wattwise.ms5.service.PlanService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/assistant/plans")
@RequiredArgsConstructor
@Tag(name = "Energy-saving plans")
public class PlanController {

    private final PlanService service;

    @Operation(summary = "Create a plan with its actions")
    @PostMapping
    public ResponseEntity<EnergySavingPlan> create(@Valid @RequestBody PlanRequest request) {
        EnergySavingPlan created = service.create(request);
        return ResponseEntity.created(URI.create("/api/v1/assistant/plans/" + created.getId())).body(created);
    }

    @Operation(summary = "Plans of a household")
    @GetMapping
    public List<EnergySavingPlan> list(@RequestParam String householdId) {
        return service.list(householdId);
    }

    @Operation(summary = "One plan")
    @GetMapping("/{planId}")
    public EnergySavingPlan get(@PathVariable String planId) {
        return service.get(planId);
    }

    @Operation(summary = "Activate, complete or cancel a plan")
    @PatchMapping("/{planId}")
    public EnergySavingPlan changeStatus(@PathVariable String planId, @Valid @RequestBody PlanUpdate update) {
        return service.changeStatus(planId, update.status());
    }

    @Operation(summary = "Mark an action done or not done")
    @PatchMapping("/{planId}/actions/{actionId}")
    public EnergySavingPlan updateAction(@PathVariable String planId, @PathVariable String actionId,
                                         @Valid @RequestBody ActionUpdate update) {
        return service.setActionDone(planId, actionId, update.done());
    }

    @Operation(summary = "Delete a plan")
    @DeleteMapping("/{planId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String planId) {
        service.delete(planId);
    }
}
