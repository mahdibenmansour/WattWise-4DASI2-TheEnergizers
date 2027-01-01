package tn.wattwise.ms2.dto;

import java.math.BigDecimal;

/**
 * Internal answer for MS5 (simulations) and MS4 (baseline).
 * MS5's Feign client reads forecastKwh and tariffTndPerKwh: do not rename them.
 * @param tariffTndPerKwh price before tax of the tier the forecast reaches: what one saved kWh is worth
 */
public record ConsumptionSummary(Long householdId, BigDecimal forecastKwh, BigDecimal tariffTndPerKwh,
                                 BigDecimal averageMonthlyKwh, int months) {
}
