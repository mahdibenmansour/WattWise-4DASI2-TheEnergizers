package tn.esprit.wattwise.household.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tn.esprit.wattwise.household.model.Household;
import tn.esprit.wattwise.household.repository.HouseholdRepository;

import java.time.LocalDateTime;

/** "dev" profile only: one household (id 1), to try the meters before the household API exists. */
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DemoData implements CommandLineRunner {

    private final HouseholdRepository households;

    @Override
    public void run(String... args) {
        if (households.count() > 0) return;
        Household household = new Household();
        household.setName("Demo household");
        household.setCity("Tunis");
        household.setNumberOfOccupants(4);
        household.setCreatedAt(LocalDateTime.now());
        households.save(household);
    }
}
