package tn.esprit.wattwise.solar.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tn.esprit.wattwise.solar.repository.HouseholdRefRepository;
import tn.esprit.wattwise.solar.service.HouseholdSyncService;

import java.util.stream.LongStream;

/** DEMO_DATA=true: accepts household 1 (demo data of MS1) and 12 (demo data of MS2) without waiting for MS1's events. */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "wattwise.demo-data", havingValue = "true")
public class DemoData implements CommandLineRunner {

    private final HouseholdRefRepository households;
    private final HouseholdSyncService sync;

    @Override
    public void run(String... args) {
        LongStream.of(1, 12).filter(id -> !households.existsById(id)).forEach(sync::register);
    }
}
