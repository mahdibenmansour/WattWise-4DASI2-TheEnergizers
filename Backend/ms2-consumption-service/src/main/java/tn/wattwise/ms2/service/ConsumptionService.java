package tn.wattwise.ms2.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.wattwise.ms2.dto.*;
import tn.wattwise.ms2.exception.BusinessException;
import tn.wattwise.ms2.messaging.ConsumptionEventPublisher;
import tn.wattwise.ms2.model.*;
import tn.wattwise.ms2.repository.*;
import tn.wattwise.ms2.service.ConsumptionCalculator.Consumption;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

/** Meter readings and the consumption measured from them. */
@Service
@RequiredArgsConstructor
public class ConsumptionService {

    private final MeterRefRepository meterRefs;
    private final MeterReadingRepository readings;
    private final ConsumptionRecordRepository records;
    private final ConsumptionEventPublisher events;

    /** Saves the reading, recomputes the periods it touches and queues the events, all in one transaction. */
    @Transactional
    public ReadingResult recordReading(ReadingRequest request) {
        MeterRef meter = meterRefs.lockMeter(request.meterId())
                .orElseThrow(() -> BusinessException.notFound("METER_NOT_FOUND", "Meter " + request.meterId()
                        + " is unknown. If it was just registered, try again in a few seconds"));
        if (!meter.getHouseholdId().equals(request.householdId())) {
            throw BusinessException.forbidden("METER_NOT_IN_HOUSEHOLD",
                    "Meter " + request.meterId() + " does not belong to household " + request.householdId());
        }

        NavigableMap<LocalDate, BigDecimal> index = new TreeMap<>();
        readings.findByMeterIdOrderByReadingDateAsc(meter.getMeterId())
                .forEach(r -> index.put(r.getReadingDate(), r.getReadingValueKWh()));
        checkReading(index, request);

        MeterReading reading = new MeterReading();
        reading.setMeterId(meter.getMeterId());
        reading.setHouseholdId(meter.getHouseholdId());
        reading.setReadingValueKWh(request.readingValueKWh());
        reading.setReadingDate(request.readingDate());
        reading.setSource(request.source() == null ? ReadingSource.MANUAL : request.source());
        readings.save(reading);
        index.put(reading.getReadingDate(), reading.getReadingValueKWh());

        return new ReadingResult(ReadingResponse.from(reading),
                updateConsumption(meter, index, reading.getReadingDate()).stream().map(ConsumptionResponse::from).toList());
    }

    /** The index of a meter never goes down, also when an old reading is added afterwards. */
    private static void checkReading(NavigableMap<LocalDate, BigDecimal> index, ReadingRequest request) {
        LocalDate date = request.readingDate();
        if (index.containsKey(date)) {
            throw BusinessException.conflict("READING_ALREADY_EXISTS",
                    "Meter " + request.meterId() + " already has a reading for " + date);
        }
        Map.Entry<LocalDate, BigDecimal> previous = index.lowerEntry(date);
        if (previous != null && request.readingValueKWh().compareTo(previous.getValue()) < 0) {
            throw BusinessException.unprocessable("READING_LOWER_THAN_PREVIOUS", "Reading " + request.readingValueKWh()
                    + " is lower than the reading of " + previous.getKey() + " (" + previous.getValue() + ")");
        }
        Map.Entry<LocalDate, BigDecimal> next = index.higherEntry(date);
        if (next != null && request.readingValueKWh().compareTo(next.getValue()) > 0) {
            throw BusinessException.unprocessable("READING_HIGHER_THAN_NEXT", "Reading " + request.readingValueKWh()
                    + " is higher than the reading of " + next.getKey() + " (" + next.getValue() + ")");
        }
    }

    /** Only the periods between the neighbours of the new reading can change. */
    private List<ConsumptionRecord> updateConsumption(MeterRef meter, NavigableMap<LocalDate, BigDecimal> index, LocalDate date) {
        List<ConsumptionRecord> changed = new ArrayList<>();
        for (LocalDate day : List.of(date, date.plusDays(1))) {
            ConsumptionCalculator.daily(index, day)
                    .flatMap(c -> save(meter, PeriodType.DAILY, day, day, c)).ifPresent(changed::add);
        }

        LocalDate previous = index.lowerKey(date);
        LocalDate next = index.higherKey(date);
        YearMonth lastMonth = YearMonth.from(next == null ? date : next);
        for (YearMonth m = YearMonth.from(previous == null ? date : previous); !m.isAfter(lastMonth); m = m.plusMonths(1)) {
            YearMonth month = m;
            ConsumptionCalculator.monthly(index, month)
                    .flatMap(c -> save(meter, PeriodType.MONTHLY, month.atDay(1), month.atEndOfMonth(), c))
                    .ifPresent(r -> {
                        changed.add(r);
                        events.consumptionCalculated(r);
                    });
        }
        return changed;
    }

    /** Creates or updates the record of the period; empty when nothing changed. */
    private Optional<ConsumptionRecord> save(MeterRef meter, PeriodType type, LocalDate first, LocalDate last, Consumption c) {
        ConsumptionRecord record = records
                .findByMeterIdAndPeriodTypeAndPeriodEndBetween(meter.getMeterId(), type, first, last)
                .orElseGet(ConsumptionRecord::new);
        if (record.getId() != null && record.getConsumedKWh().compareTo(c.kWh()) == 0
                && record.getPeriodStart().equals(c.start()) && record.getPeriodEnd().equals(c.end())) {
            return Optional.empty();
        }
        record.setMeterId(meter.getMeterId());
        record.setHouseholdId(meter.getHouseholdId());
        record.setPeriodType(type);
        record.setPeriodStart(c.start());
        record.setPeriodEnd(c.end());
        record.setConsumedKWh(c.kWh());
        record.setComplete(c.complete());
        return Optional.of(records.save(record));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReadingResponse> readings(Long householdId, LocalDate from, LocalDate to, int page, int size) {
        requireHousehold(householdId);
        return PageResponse.of(readings.search(householdId, from, to, PageRequest.of(page, size)), ReadingResponse::from);
    }

    @Transactional(readOnly = true)
    public PageResponse<ConsumptionResponse> history(Long householdId, PeriodType type, LocalDate from, LocalDate to,
                                                     int page, int size) {
        requireHousehold(householdId);
        return PageResponse.of(records.search(householdId, type, from, to, PageRequest.of(page, size)), ConsumptionResponse::from);
    }

    @Transactional(readOnly = true)
    public ComparisonResponse compare(Long householdId, YearMonth period) {
        requireHousehold(householdId);
        List<ConsumptionRecord> current = month(householdId, period);
        if (current.isEmpty()) {
            throw BusinessException.notFound("NO_CONSUMPTION", "No consumption measured for " + period);
        }
        List<ConsumptionRecord> before = month(householdId, period.minusMonths(1));
        BigDecimal now = total(current);
        BigDecimal previous = before.isEmpty() ? null : total(before);
        BigDecimal difference = previous == null ? null : now.subtract(previous);
        BigDecimal percent = previous == null || previous.signum() == 0 ? null
                : difference.multiply(BigDecimal.valueOf(100)).divide(previous, 1, RoundingMode.HALF_UP);
        boolean complete = !before.isEmpty()
                && current.stream().allMatch(ConsumptionRecord::isComplete)
                && before.stream().allMatch(ConsumptionRecord::isComplete);
        return new ComparisonResponse(householdId, period.toString(), now, period.minusMonths(1).toString(),
                previous, difference, percent, complete);
    }

    private List<ConsumptionRecord> month(Long householdId, YearMonth month) {
        return records.findByHouseholdIdAndPeriodTypeAndPeriodEndBetween(
                householdId, PeriodType.MONTHLY, month.atDay(1), month.atEndOfMonth());
    }

    private static BigDecimal total(List<ConsumptionRecord> list) {
        return list.stream().map(ConsumptionRecord::getConsumedKWh).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void requireHousehold(Long householdId) {
        if (!meterRefs.existsByHouseholdId(householdId)) {
            throw BusinessException.notFound("HOUSEHOLD_NOT_FOUND", "No meter is known for household " + householdId);
        }
    }
}
