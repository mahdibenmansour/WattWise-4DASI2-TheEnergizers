package tn.wattwise.ms2.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;

/**
 * Pure computation, no database. Input: the readings of one meter, date -> meter index at the end of that day.
 *
 * consumedKWh = index(end) - index(start). People rarely read their meter exactly on the last day of the month,
 * so the index at a month boundary is interpolated between the reading before and the reading after.
 */
public final class ConsumptionCalculator {

    public record Consumption(LocalDate start, LocalDate end, BigDecimal kWh, boolean complete) {
    }

    private ConsumptionCalculator() {
    }

    /** Consumption of a month, limited to the days covered by readings; empty if none is covered. */
    public static Optional<Consumption> monthly(NavigableMap<LocalDate, BigDecimal> readings, YearMonth month) {
        if (readings.size() < 2) return Optional.empty();
        LocalDate before = month.atDay(1).minusDays(1); // the month starts at the end of the previous day
        LocalDate last = month.atEndOfMonth();
        LocalDate from = readings.firstKey().isAfter(before) ? readings.firstKey() : before;
        LocalDate to = readings.lastKey().isBefore(last) ? readings.lastKey() : last;
        if (!from.isBefore(to)) return Optional.empty();
        BigDecimal kWh = indexAt(readings, to).subtract(indexAt(readings, from)).setScale(3, RoundingMode.HALF_UP);
        return Optional.of(new Consumption(from.plusDays(1), to, kWh, from.equals(before) && to.equals(last)));
    }

    /** Consumption of a day: only when the meter was read that day and the day before. */
    public static Optional<Consumption> daily(NavigableMap<LocalDate, BigDecimal> readings, LocalDate day) {
        BigDecimal end = readings.get(day);
        BigDecimal start = readings.get(day.minusDays(1));
        if (end == null || start == null) return Optional.empty();
        return Optional.of(new Consumption(day, day, end.subtract(start), true));
    }

    private static BigDecimal indexAt(NavigableMap<LocalDate, BigDecimal> readings, LocalDate date) {
        Map.Entry<LocalDate, BigDecimal> a = readings.floorEntry(date);
        Map.Entry<LocalDate, BigDecimal> b = readings.ceilingEntry(date);
        if (a.getKey().equals(b.getKey())) return a.getValue();
        BigDecimal daysFromA = BigDecimal.valueOf(ChronoUnit.DAYS.between(a.getKey(), date));
        BigDecimal daysTotal = BigDecimal.valueOf(ChronoUnit.DAYS.between(a.getKey(), b.getKey()));
        return a.getValue().add(b.getValue().subtract(a.getValue())
                .multiply(daysFromA).divide(daysTotal, 6, RoundingMode.HALF_UP));
    }
}
