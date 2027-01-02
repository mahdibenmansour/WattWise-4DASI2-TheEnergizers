package tn.esprit.wattwise.solar.dto;

import tn.esprit.wattwise.solar.model.ProductionRecord;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Function;

/**
 * Energy of one month. Calculated from the production records each time and not stored,
 * so it can never disagree with them.
 */
public record SolarEnergyBalance(Long installationId, YearMonth month, int recordedDays,
                                 BigDecimal totalProducedKWh, BigDecimal totalSelfConsumedKWh,
                                 BigDecimal totalExportedKWh, BigDecimal selfConsumptionRatePercent) {

    public static SolarEnergyBalance of(Long installationId, YearMonth month, List<ProductionRecord> records) {
        BigDecimal produced = sum(records, ProductionRecord::getProducedKWh);
        BigDecimal selfConsumed = sum(records, ProductionRecord::getSelfConsumedKWh);
        BigDecimal exported = sum(records, ProductionRecord::getExportedKWh);
        BigDecimal rate = produced.signum() == 0 ? BigDecimal.ZERO
                : selfConsumed.multiply(BigDecimal.valueOf(100)).divide(produced, 1, RoundingMode.HALF_UP);
        return new SolarEnergyBalance(installationId, month, records.size(), produced, selfConsumed, exported, rate);
    }

    private static BigDecimal sum(List<ProductionRecord> records, Function<ProductionRecord, BigDecimal> field) {
        return records.stream().map(field).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
