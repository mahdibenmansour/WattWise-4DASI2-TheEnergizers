package tn.wattwise.ms5.dto;

import jakarta.validation.constraints.*;

public record SimulationRequest(
        @NotBlank String householdId,
        String applianceId,
        @NotBlank String scenario,
        @Positive @Max(100) double reductionPercent) {
}
