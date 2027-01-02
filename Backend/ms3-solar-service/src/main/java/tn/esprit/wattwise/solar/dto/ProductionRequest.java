package tn.esprit.wattwise.solar.dto;

import jakarta.validation.constraints.*;
import tn.esprit.wattwise.solar.model.RecordSource;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProductionRequest(
        @NotNull @PastOrPresent LocalDate recordDate,
        @NotNull @PositiveOrZero @Digits(integer = 9, fraction = 3) BigDecimal producedKWh,
        @NotNull @PositiveOrZero @Digits(integer = 9, fraction = 3) BigDecimal selfConsumedKWh,
        @NotNull @PositiveOrZero @Digits(integer = 9, fraction = 3) BigDecimal exportedKWh,
        RecordSource source) {
}
