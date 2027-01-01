package tn.wattwise.ms2.dto;

import java.math.BigDecimal;

/**
 * Household total of a month against the month before.
 * @param complete false when one of the two months is only partly measured, so the change is indicative
 * @param previousKWh null when the previous month has no data (the differences are then null too)
 */
public record ComparisonResponse(Long householdId, String period, BigDecimal consumedKWh, String previousPeriod,
                                 BigDecimal previousKWh, BigDecimal differenceKWh, BigDecimal changePercent,
                                 boolean complete) {
}
