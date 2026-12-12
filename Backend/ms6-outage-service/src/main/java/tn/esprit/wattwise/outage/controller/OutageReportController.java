package tn.esprit.wattwise.outage.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.wattwise.outage.dto.OutageReportRequest;
import tn.esprit.wattwise.outage.dto.OutageReportResponse;
import tn.esprit.wattwise.outage.service.OutageReportService;

import java.util.List;

/**
 * REST API of MS6. It maps HTTP requests to service calls and picks the status code.
 * Errors (400, 404, 409) are turned into responses by GlobalExceptionHandler.
 */
@RestController
@RequestMapping("/api/v1/outages")
@Tag(name = "Outage reports", description = "Report power cuts and mark power as restored")
public class OutageReportController {

    private final OutageReportService service;

    public OutageReportController(OutageReportService service) {
        this.service = service;
    }

    @PostMapping("/reports")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Report a power cut (201, or 400 if the body is invalid)")
    public OutageReportResponse create(@Valid @RequestBody OutageReportRequest request) {
        return service.create(request);
    }

    @GetMapping("/reports")
    @Operation(summary = "List reports, optionally only one household's")
    public List<OutageReportResponse> findAll(@RequestParam(required = false) Long householdId) {
        return service.findAll(householdId);
    }

    @GetMapping("/reports/{id}")
    @Operation(summary = "Get one report (404 if it does not exist)")
    public OutageReportResponse findById(@PathVariable String id) {
        return service.findById(id);
    }

    @PutMapping("/reports/{id}")
    @Operation(summary = "Update a report (400 if invalid, 404 if missing)")
    public OutageReportResponse update(@PathVariable String id,
                                       @Valid @RequestBody OutageReportRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/reports/{id}")
    @Operation(summary = "Delete a report (204, or 404 if missing)")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/reports/{id}/restore")
    @Operation(summary = "Mark power as restored (404 if missing, 409 if already restored)")
    public OutageReportResponse restore(@PathVariable String id) {
        return service.restore(id);
    }

    @GetMapping("/active")
    @Operation(summary = "Power cuts still in progress, newest first")
    public List<OutageReportResponse> findActive() {
        return service.findActive();
    }
}
