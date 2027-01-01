package tn.wattwise.ms2.dto;

import tn.wattwise.ms2.model.MeterReading;
import tn.wattwise.ms2.model.ReadingSource;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReadingResponse(Long id, Long householdId, Long meterId, BigDecimal readingValueKWh,
                              LocalDate readingDate, ReadingSource source) {

    public static ReadingResponse from(MeterReading r) {
        return new ReadingResponse(r.getId(), r.getHouseholdId(), r.getMeterId(), r.getReadingValueKWh(),
                r.getReadingDate(), r.getSource());
    }
}
