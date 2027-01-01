package tn.wattwise.ms2.dto;

import tn.wattwise.ms2.model.ConsumptionRecord;
import tn.wattwise.ms2.model.PeriodType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ConsumptionResponse(Long id, Long householdId, Long meterId, PeriodType periodType,
                                  LocalDate periodStart, LocalDate periodEnd, BigDecimal consumedKWh, boolean complete) {

    public static ConsumptionResponse from(ConsumptionRecord r) {
        return new ConsumptionResponse(r.getId(), r.getHouseholdId(), r.getMeterId(), r.getPeriodType(),
                r.getPeriodStart(), r.getPeriodEnd(), r.getConsumedKWh(), r.isComplete());
    }
}
