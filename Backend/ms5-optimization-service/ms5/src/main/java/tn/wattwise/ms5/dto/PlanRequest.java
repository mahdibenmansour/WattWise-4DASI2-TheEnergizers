package tn.wattwise.ms5.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public record PlanRequest(
        @NotBlank String householdId,
        @NotBlank String title,
        @Positive @Max(100) double targetReductionPercent,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotEmpty List<@Valid Action> actions) {

    public record Action(@NotBlank String description, LocalDate dueDate) {
    }
}
