package tn.esprit.wattwise.solar.messaging;

import tn.esprit.wattwise.solar.model.ProductionRecord;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SolarProductionRecordedPayload(Long householdId, Long installationId, Long recordId, LocalDate recordDate,
                                             BigDecimal producedKWh, BigDecimal selfConsumedKWh, BigDecimal exportedKWh) {

    public static SolarProductionRecordedPayload from(ProductionRecord r) {
        return new SolarProductionRecordedPayload(r.getInstallation().getHouseholdId(), r.getInstallation().getId(),
                r.getId(), r.getRecordDate(), r.getProducedKWh(), r.getSelfConsumedKWh(), r.getExportedKWh());
    }
}
