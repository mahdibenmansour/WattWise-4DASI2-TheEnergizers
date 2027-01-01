package tn.esprit.wattwise.household.dto;

import tn.esprit.wattwise.household.model.ElectricityMeter;
import tn.esprit.wattwise.household.model.MeterStatus;
import tn.esprit.wattwise.household.model.MeterType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MeterResponse(Long id, Long householdId, String meterNumber, MeterType meterType,
                            BigDecimal subscribedPower, MeterStatus status, LocalDate installedAt) {

    public static MeterResponse from(ElectricityMeter m) {
        return new MeterResponse(m.getId(), m.getHousehold().getId(), m.getMeterNumber(), m.getMeterType(),
                m.getSubscribedPower(), m.getStatus(), m.getInstalledAt());
    }
}
