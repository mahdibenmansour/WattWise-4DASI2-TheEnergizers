package tn.wattwise.ms2.dto;

import java.util.List;

/** @param updatedConsumption records created or changed by this reading (empty for the first reading of a meter) */
public record ReadingResult(ReadingResponse reading, List<ConsumptionResponse> updatedConsumption) {
}
