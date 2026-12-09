package tn.wattwise.ms5.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.wattwise.ms5.client.ConsumptionClient;
import tn.wattwise.ms5.client.ConsumptionSummary;
import tn.wattwise.ms5.exception.ServiceUnavailableException;
import tn.wattwise.ms5.model.ForecastCache;
import tn.wattwise.ms5.model.ForecastSource;
import tn.wattwise.ms5.repository.ConsumptionSnapshotRepository;
import tn.wattwise.ms5.repository.ForecastCacheRepository;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ForecastService {

    private static final Logger log = LoggerFactory.getLogger(ForecastService.class);

    private final ConsumptionClient client;
    private final ForecastCacheRepository cache;
    private final ConsumptionSnapshotRepository snapshots;

    @Value("${wattwise.default-tariff-tnd}")
    private double defaultTariff;

    @CircuitBreaker(name = "ms2", fallbackMethod = "fallback")
    public Forecast forecast(String householdId) {
        ConsumptionSummary s = client.summary(householdId);
        cache.save(new ForecastCache(householdId, s.forecastKwh(), s.tariffTndPerKwh(), Instant.now()));
        return new Forecast(s.forecastKwh(), s.tariffTndPerKwh(), ForecastSource.LIVE);
    }

    /** MS2 is down: last cached answer, else the last consumption we received by event. */
    Forecast fallback(String householdId, Throwable cause) {
        log.warn("MS2 unavailable for household {}: {}", householdId, cause.toString());
        return cache.findById(householdId)
                .map(c -> new Forecast(c.getForecastKwh(), c.getTariffTndPerKwh(), ForecastSource.CACHED))
                .or(() -> snapshots.findByHouseholdIdOrderByPeriodStartDesc(householdId).stream()
                        .findFirst()
                        .map(s -> new Forecast(s.getConsumedKwh(), defaultTariff, ForecastSource.LOCAL_ESTIMATE)))
                .orElseThrow(() -> new ServiceUnavailableException(
                        "Consumption service unavailable and no cached forecast"));
    }
}
