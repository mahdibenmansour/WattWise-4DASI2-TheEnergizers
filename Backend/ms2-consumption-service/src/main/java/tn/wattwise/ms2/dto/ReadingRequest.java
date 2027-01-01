package tn.wattwise.ms2.dto;

import jakarta.validation.constraints.*;
import tn.wattwise.ms2.model.ReadingSource;

import java.math.BigDecimal;
import java.time.LocalDate;

/** @param source optional, MANUAL by default */
public record ReadingRequest(
        @NotNull @Positive Long householdId,
        @NotNull @Positive Long meterId,
        @NotNull @PositiveOrZero @Digits(integer = 11, fraction = 3) BigDecimal readingValueKWh,
        @NotNull @PastOrPresent LocalDate readingDate,
        ReadingSource source
) {
}
