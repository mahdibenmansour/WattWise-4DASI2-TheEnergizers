package tn.wattwise.ms2.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Forecast of the household, i.e. the sum of its meters (STEG bills each meter separately).
 * @param predictedBill null when no tariff plan covers the predicted month
 * @param metersWithoutHistory meters left out because they have too few complete months
 */
public record ForecastResponse(Long householdId, int basedOnMonths, BigDecimal predictedKWh, BigDecimal predictedBill,
                               BigDecimal confidenceLevel, List<MeterForecast> meters, List<Long> metersWithoutHistory) {

    public record MeterForecast(Long meterId, String period, BigDecimal predictedKWh, BigDecimal predictedBill,
                                BigDecimal confidenceLevel) {
    }
}
