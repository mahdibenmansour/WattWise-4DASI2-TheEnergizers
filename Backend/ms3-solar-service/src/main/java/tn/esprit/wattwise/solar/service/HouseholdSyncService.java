package tn.esprit.wattwise.solar.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.wattwise.solar.model.HouseholdRef;
import tn.esprit.wattwise.solar.model.SolarInstallation;
import tn.esprit.wattwise.solar.repository.HouseholdRefRepository;
import tn.esprit.wattwise.solar.repository.ProductionRecordRepository;
import tn.esprit.wattwise.solar.repository.SolarInstallationRepository;

import java.time.Instant;

/** Keeps MS3's data in line with the households of MS1. */
@Service
@RequiredArgsConstructor
public class HouseholdSyncService {

    private final HouseholdRefRepository households;
    private final SolarInstallationRepository installations;
    private final ProductionRecordRepository records;

    @Transactional
    public void register(Long householdId) {
        households.save(new HouseholdRef(householdId, Instant.now()));
    }

    @Transactional
    public void delete(Long householdId) {
        for (SolarInstallation installation : installations.findByHouseholdIdOrderById(householdId)) {
            records.deleteByInstallation(installation);
            installations.delete(installation);
        }
        households.deleteById(householdId);
    }
}
