package tn.wattwise.ms2.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Amounts in TND. */
public record BillResponse(Long id, Long householdId, Long consumptionRecordId, LocalDate periodStart, LocalDate periodEnd,
                           BigDecimal consumedKWh, BigDecimal energyCost, BigDecimal fixedFee, BigDecimal taxes,
                           BigDecimal totalAmount, List<TierCost> tiers, String tariffPlan, Instant generatedAt) {

    public record TierCost(int tierOrder, BigDecimal kWh, BigDecimal cost) {
    }
}
