package tn.wattwise.ms2.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tn.wattwise.ms2.dto.ReadingRequest;
import tn.wattwise.ms2.dto.TariffPlanRequest;
import tn.wattwise.ms2.model.ReadingSource;
import tn.wattwise.ms2.repository.MeterRefRepository;
import tn.wattwise.ms2.repository.TariffPlanRepository;
import tn.wattwise.ms2.service.ConsumptionService;
import tn.wattwise.ms2.service.HouseholdSyncService;
import tn.wattwise.ms2.service.TariffService;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.YearMonth;

/** "dev" profile only: household 12 with meter 3 and synthetic readings, to demo MS2 before MS1 exists. */
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DemoData implements CommandLineRunner {

    private static final int[] MONTHLY_KWH = {290, 305, 330, 320, 345, 412};

    private final MeterRefRepository meterRefs;
    private final TariffPlanRepository plans;
    private final HouseholdSyncService households;
    private final TariffService tariffs;
    private final ConsumptionService consumption;
    private final ObjectMapper mapper;

    @Override
    public void run(String... args) throws Exception {
        if (plans.count() == 0) {
            try (InputStream json = new ClassPathResource("demo/tariff-example.json").getInputStream()) {
                tariffs.create(mapper.readValue(json, TariffPlanRequest.class));
            }
        }
        if (meterRefs.count() > 0) return;
        households.registerMeter(12L, 3L);
        int index = 15000;
        YearMonth month = YearMonth.now().minusMonths(MONTHLY_KWH.length + 1);
        read(index, month);
        for (int kWh : MONTHLY_KWH) {
            index += kWh;
            month = month.plusMonths(1);
            read(index, month);
        }
    }

    private void read(int index, YearMonth month) {
        consumption.recordReading(new ReadingRequest(12L, 3L, BigDecimal.valueOf(index), month.atEndOfMonth(), ReadingSource.IMPORTED));
    }
}
