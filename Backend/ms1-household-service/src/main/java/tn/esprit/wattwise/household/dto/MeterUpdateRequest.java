package tn.esprit.wattwise.household.dto;

import jakarta.validation.constraints.*;
import tn.esprit.wattwise.household.model.MeterType;

import java.math.BigDecimal;
import java.time.LocalDate;

/** The meter number cannot change: a new number means a new meter. */
public record MeterUpdateRequest(
        @NotNull MeterType meterType,
        @NotNull @Positive @Digits(integer = 6, fraction = 2) BigDecimal subscribedPower,
        @PastOrPresent LocalDate installedAt
) {
}
