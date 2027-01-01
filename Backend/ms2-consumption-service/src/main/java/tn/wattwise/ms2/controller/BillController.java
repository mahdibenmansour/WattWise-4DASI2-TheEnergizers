package tn.wattwise.ms2.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.wattwise.ms2.dto.BillRequest;
import tn.wattwise.ms2.dto.BillResponse;
import tn.wattwise.ms2.dto.PageResponse;
import tn.wattwise.ms2.service.BillService;

@RestController
@RequestMapping("/api/v1/bills")
@RequiredArgsConstructor
@Tag(name = "Bills", description = "Estimated bills in TND")
public class BillController {

    private final BillService bills;

    @Operation(summary = "Estimate the bill of a monthly consumption record",
            description = "404 unknown record, 422 no tariff for that period")
    @PostMapping("/estimates")
    @ResponseStatus(HttpStatus.CREATED)
    public BillResponse estimate(@Valid @RequestBody BillRequest request) {
        return bills.estimate(request.consumptionRecordId());
    }

    @Operation(summary = "Bill estimates of a household, newest first")
    @GetMapping("/{householdId}")
    public PageResponse<BillResponse> list(@PathVariable Long householdId,
                                           @RequestParam(defaultValue = "0") @Min(0) int page,
                                           @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return bills.list(householdId, page, size);
    }
}
