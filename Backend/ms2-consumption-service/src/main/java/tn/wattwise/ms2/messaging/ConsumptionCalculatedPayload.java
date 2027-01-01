package tn.wattwise.ms2.messaging;

import tn.wattwise.ms2.model.ConsumptionRecord;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Contract: contracts/events/consumption-calculated.v1.json (read by MS4 and MS5). */
public record ConsumptionCalculatedPayload(Long householdId, Long recordId, Long meterId, LocalDate periodStart,
                                           LocalDate periodEnd, BigDecimal consumedKWh) {

    public static ConsumptionCalculatedPayload from(ConsumptionRecord r) {
        return new ConsumptionCalculatedPayload(r.getHouseholdId(), r.getId(), r.getMeterId(),
                r.getPeriodStart(), r.getPeriodEnd(), r.getConsumedKWh());
    }
}
