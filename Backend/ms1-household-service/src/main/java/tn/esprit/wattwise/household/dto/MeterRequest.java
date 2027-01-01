package tn.esprit.wattwise.household.dto;

import jakarta.validation.constraints.*;
import tn.esprit.wattwise.household.model.MeterType;

import java.math.BigDecimal;
import java.time.LocalDate;

/** @param subscribedPower in kVA */
public record MeterRequest(
        @NotNull @Pattern(regexp = "[0-9A-Za-z-]{1,30}", message = "must contain 1 to 30 letters, digits or dashes")
        String meterNumber,
        @NotNull MeterType meterType,
        @NotNull @Positive @Digits(integer = 6, fraction = 2) BigDecimal subscribedPower,
        @PastOrPresent LocalDate installedAt
) {
}
