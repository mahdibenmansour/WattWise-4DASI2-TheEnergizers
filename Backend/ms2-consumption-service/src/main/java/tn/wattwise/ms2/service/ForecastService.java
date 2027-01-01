package tn.wattwise.ms2.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.wattwise.ms2.dto.ConsumptionSummary;
import tn.wattwise.ms2.dto.ForecastResponse;
import tn.wattwise.ms2.dto.ForecastResponse.MeterForecast;
import tn.wattwise.ms2.exception.BusinessException;
import tn.wattwise.ms2.model.*;
import tn.wattwise.ms2.repository.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

/** Predicts next month's consumption and bill from the last complete months. */
@Service
@RequiredArgsConstructor
public class ForecastService {

    private final MeterRefRepository meterRefs;
    private final ConsumptionRecordRepository records;
    private final ConsumptionForecastRepository forecasts;
    private final TariffPlanRepository plans;

    /** One meter's stored forecast and the average it was built from. */
    private record Result(ConsumptionForecast forecast, BigDecimal averageKWh) {
    }

    @Transactional
    public ForecastResponse forecast(Long householdId, int months) {
        List<Long> skipped = new ArrayList<>();
        List<Result> results = compute(householdId, months, skipped);

        BigDecimal kWh = BigDecimal.ZERO;
        BigDecimal bill = BigDecimal.ZERO;
        BigDecimal confidence = BigDecimal.ONE;
        List<MeterForecast> meters = new ArrayList<>();
        for (Result result : results) {
            ConsumptionForecast f = result.forecast();
            kWh = kWh.add(f.getPredictedKWh());
            bill = bill == null || f.getPredictedBill() == null ? null : bill.add(f.getPredictedBill());
            confidence = confidence.min(f.getConfidenceLevel()); // as reliable as the least regular meter
            meters.add(new MeterForecast(f.getMeterId(), YearMonth.from(f.getForecastPeriod()).toString(),
                    f.getPredictedKWh(), f.getPredictedBill(), f.getConfidenceLevel()));
        }
        return new ForecastResponse(householdId, months, kWh, bill, confidence, meters, skipped);
    }

    @Transactional
    public ConsumptionSummary summary(Long householdId, int months) {
        List<Result> results = compute(householdId, months, new ArrayList<>());
        BigDecimal kWh = BigDecimal.ZERO;
        BigDecimal average = BigDecimal.ZERO;
        BigDecimal price = null;
        for (Result result : results) {
            ConsumptionForecast f = result.forecast();
            if (f.getTariffPlan() == null) {
                throw BusinessException.unprocessable("NO_ACTIVE_TARIFF",
                        "No active tariff plan for " + YearMonth.from(f.getForecastPeriod()));
            }
            kWh = kWh.add(f.getPredictedKWh());
            average = average.add(result.averageKWh());
            // several meters: the price of the one that reaches the highest tier
            BigDecimal reached = f.getTariffPlan().getTierForConsumption(f.getPredictedKWh()).getPricePerKWh();
            price = price == null ? reached : price.max(reached);
        }
        return new ConsumptionSummary(householdId, kWh, price, average, months);
    }

    private List<Result> compute(Long householdId, int months, List<Long> skipped) {
        // the lock avoids two simultaneous requests inserting the same forecast
        List<MeterRef> meters = meterRefs.lockHousehold(householdId);
        if (meters.isEmpty()) {
            throw BusinessException.notFound("HOUSEHOLD_NOT_FOUND", "No meter is known for household " + householdId);
        }
        List<Result> results = new ArrayList<>();
        for (MeterRef meter : meters) {
            List<ConsumptionRecord> history = new ArrayList<>(records
                    .findByMeterIdAndPeriodTypeAndCompleteTrueOrderByPeriodEndDesc(
                            meter.getMeterId(), PeriodType.MONTHLY, Limit.of(months)));
            if (history.size() < months) {
                skipped.add(meter.getMeterId());
            } else {
                Collections.reverse(history); // oldest first
                results.add(predict(meter, history));
            }
        }
        if (results.isEmpty()) {
            throw BusinessException.unprocessable("NOT_ENOUGH_HISTORY",
                    "A forecast needs " + months + " complete months of consumption");
        }
        return results;
    }

    private Result predict(MeterRef meter, List<ConsumptionRecord> history) {
        List<BigDecimal> values = history.stream().map(ConsumptionRecord::getConsumedKWh).toList();
        ForecastCalculator.Prediction prediction = ForecastCalculator.nextMonth(values);
        LocalDate period = history.get(history.size() - 1).month().plusMonths(1).atDay(1);
        TariffPlan plan = plans.findActiveOn(period).orElse(null);

        ConsumptionForecast forecast = forecasts.findByMeterIdAndForecastPeriod(meter.getMeterId(), period)
                .orElseGet(ConsumptionForecast::new);
        forecast.setHouseholdId(meter.getHouseholdId());
        forecast.setMeterId(meter.getMeterId());
        forecast.setForecastPeriod(period);
        forecast.setPredictedKWh(prediction.kWh());
        forecast.setConfidenceLevel(prediction.confidence());
        forecast.setTariffPlan(plan);
        forecast.setPredictedBill(plan == null ? null : BillCalculator.calculate(prediction.kWh(), plan).total());

        BigDecimal average = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(values.size()), 3, RoundingMode.HALF_UP);
        return new Result(forecasts.save(forecast), average);
    }
}
