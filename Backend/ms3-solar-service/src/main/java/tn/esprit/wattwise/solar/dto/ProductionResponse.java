package tn.esprit.wattwise.solar.dto;

import tn.esprit.wattwise.solar.model.ProductionRecord;
import tn.esprit.wattwise.solar.model.RecordSource;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProductionResponse(Long id, Long installationId, LocalDate recordDate, BigDecimal producedKWh,
                                 BigDecimal selfConsumedKWh, BigDecimal exportedKWh, RecordSource source) {

    public static ProductionResponse from(ProductionRecord r) {
        return new ProductionResponse(r.getId(), r.getInstallation().getId(), r.getRecordDate(), r.getProducedKWh(),
                r.getSelfConsumedKWh(), r.getExportedKWh(), r.getSource());
    }
}
