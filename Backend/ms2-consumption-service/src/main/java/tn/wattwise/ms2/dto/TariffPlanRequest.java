package tn.wattwise.ms2.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * @param taxRate fraction: 0.19 means 19 %
 * @param tiers from the cheapest band to the last one, without holes; only the last maxKWh is null
 */
public record TariffPlanRequest(
        @NotBlank @Size(max = 255) String name,
        @NotNull @PositiveOrZero @Digits(integer = 7, fraction = 3) BigDecimal fixedFee,
        @NotNull @DecimalMin("0") @DecimalMax("1") @Digits(integer = 1, fraction = 4) BigDecimal taxRate,
        @NotNull LocalDate effectiveFrom,
        LocalDate effectiveTo,
        @NotEmpty List<@Valid @NotNull Tier> tiers
) {
    public record Tier(
            @NotNull @PositiveOrZero @Digits(integer = 11, fraction = 3) BigDecimal minKWh,
            @Positive @Digits(integer = 11, fraction = 3) BigDecimal maxKWh,
            @NotNull @PositiveOrZero @Digits(integer = 6, fraction = 4) BigDecimal pricePerKWh) {
    }
}
