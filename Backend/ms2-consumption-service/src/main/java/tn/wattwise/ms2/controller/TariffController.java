package tn.wattwise.ms2.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.wattwise.ms2.dto.TariffPlanRequest;
import tn.wattwise.ms2.dto.TariffPlanResponse;
import tn.wattwise.ms2.service.TariffService;

@RestController
@RequestMapping("/api/v1/tariffs")
@RequiredArgsConstructor
@Tag(name = "Tariffs", description = "STEG tariff plans (also read by MS3)")
public class TariffController {

    private final TariffService tariffs;

    @Operation(summary = "Tariff plan valid today, with its tiers")
    @GetMapping("/current")
    public TariffPlanResponse current() {
        return tariffs.current();
    }

    @Operation(summary = "Create a tariff plan (administrator)",
            description = "Ends the current open-ended plan the day before. 409 when dates overlap otherwise")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TariffPlanResponse create(@Valid @RequestBody TariffPlanRequest request) {
        return tariffs.create(request);
    }
}
