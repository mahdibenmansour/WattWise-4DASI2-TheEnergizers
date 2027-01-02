package tn.esprit.wattwise.solar.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.esprit.wattwise.solar.client.TariffClient;
import tn.esprit.wattwise.solar.client.TariffPlan;
import tn.esprit.wattwise.solar.dto.SolarSavings.TariffSource;
import tn.esprit.wattwise.solar.model.TariffSnapshot;
import tn.esprit.wattwise.solar.repository.TariffSnapshotRepository;

import java.math.BigDecimal;
import java.time.Instant;

/** Gets the electricity rate from MS2, and always has an answer even when MS2 is down. */
@Slf4j
@Service
@RequiredArgsConstructor
public class TariffService {

    public record Rate(BigDecimal perKWh, TariffSource source) {
    }

    private final TariffClient ms2;
    private final TariffSnapshotRepository snapshots;

    /** STEG's price depends on the household's monthly consumption. We value solar energy for a typical one. */
    @Value("${wattwise.solar.reference-monthly-kwh:200}")
    private BigDecimal referenceMonthlyKWh;

    @Value("${wattwise.solar.default-tariff-tnd:0.176}")
    private BigDecimal defaultRate;

    public Rate currentRate() {
        try {
            TariffPlan plan = ms2.current();
            BigDecimal rate = plan.priceFor(referenceMonthlyKWh);
            snapshots.save(new TariffSnapshot(TariffSnapshot.ONLY_ID, plan.id(), rate, Instant.now()));
            return new Rate(rate, TariffSource.LIVE);
        } catch (RuntimeException e) { // MS2 down, too slow, circuit open or unusable answer
            log.warn("No rate from MS2, using the last known one: {}", e.toString());
            return snapshots.findById(TariffSnapshot.ONLY_ID)
                    .map(last -> new Rate(last.getRatePerKWh(), TariffSource.LAST_KNOWN))
                    .orElseGet(() -> new Rate(defaultRate, TariffSource.DEFAULT));
        }
    }
}
