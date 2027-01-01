package tn.wattwise.ms2.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.wattwise.ms2.model.MeterRef;
import tn.wattwise.ms2.repository.*;

/** Applies MS1's facts (meter registered, household deleted) to MS2's own data. */
@Service
@RequiredArgsConstructor
public class HouseholdSyncService {

    private final MeterRefRepository meterRefs;
    private final BillEstimateRepository bills;
    private final ConsumptionForecastRepository forecasts;
    private final ConsumptionRecordRepository records;
    private final MeterReadingRepository readings;

    @Transactional
    public void registerMeter(Long householdId, Long meterId) {
        meterRefs.save(new MeterRef(meterId, householdId));
    }

    /** Bills first: they reference consumption records. */
    @Transactional
    public void deleteHousehold(Long householdId) {
        var meters = meterRefs.lockHousehold(householdId);
        bills.deleteByHouseholdId(householdId);
        forecasts.deleteByHouseholdId(householdId);
        records.deleteByHouseholdId(householdId);
        readings.deleteByHouseholdId(householdId);
        meterRefs.deleteAll(meters);
    }
}
