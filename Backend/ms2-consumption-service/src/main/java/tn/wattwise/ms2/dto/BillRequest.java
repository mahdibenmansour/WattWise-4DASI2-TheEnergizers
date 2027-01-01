package tn.wattwise.ms2.dto;

import jakarta.validation.constraints.NotNull;

public record BillRequest(@NotNull Long consumptionRecordId) {
}
