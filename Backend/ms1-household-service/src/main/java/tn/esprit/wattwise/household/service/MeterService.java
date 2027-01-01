package tn.esprit.wattwise.household.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.wattwise.household.dto.MeterRequest;
import tn.esprit.wattwise.household.dto.MeterResponse;
import tn.esprit.wattwise.household.dto.MeterUpdateRequest;
import tn.esprit.wattwise.household.exception.BusinessException;
import tn.esprit.wattwise.household.messaging.EventPublisher;
import tn.esprit.wattwise.household.messaging.MeterRegisteredPayload;
import tn.esprit.wattwise.household.model.ElectricityMeter;
import tn.esprit.wattwise.household.model.Household;
import tn.esprit.wattwise.household.model.MeterStatus;
import tn.esprit.wattwise.household.repository.ElectricityMeterRepository;
import tn.esprit.wattwise.household.repository.HouseholdRepository;

import java.util.List;

/** Registration and life of the STEG meters of a household. */
@Service
@RequiredArgsConstructor
public class MeterService {

    private final ElectricityMeterRepository meters;
    private final HouseholdRepository households;
    private final EventPublisher events;

    /** Saves the meter and its MeterRegistered event in one transaction. MS2 then accepts its readings. */
    @Transactional
    public MeterResponse register(Long householdId, MeterRequest request) {
        Household household = requireHousehold(householdId);
        if (meters.existsByMeterNumber(request.meterNumber())) {
            throw alreadyExists(request.meterNumber());
        }
        ElectricityMeter meter = new ElectricityMeter();
        meter.setHousehold(household);
        meter.setMeterNumber(request.meterNumber());
        meter.setMeterType(request.meterType());
        meter.setSubscribedPower(request.subscribedPower());
        meter.setInstalledAt(request.installedAt());
        try {
            meters.saveAndFlush(meter);
        } catch (DataIntegrityViolationException e) { // same number registered at the same moment
            throw alreadyExists(request.meterNumber());
        }
        events.publish("MeterRegistered", "meter.registered", new MeterRegisteredPayload(householdId, meter.getId()));
        return MeterResponse.from(meter);
    }

    @Transactional(readOnly = true)
    public List<MeterResponse> list(Long householdId) {
        requireHousehold(householdId);
        return meters.findByHouseholdIdOrderById(householdId).stream().map(MeterResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public MeterResponse get(Long householdId, Long meterId) {
        return MeterResponse.from(requireMeter(householdId, meterId));
    }

    @Transactional
    public MeterResponse update(Long householdId, Long meterId, MeterUpdateRequest request) {
        ElectricityMeter meter = requireMeter(householdId, meterId);
        if (meter.getStatus() == MeterStatus.INACTIVE) {
            throw BusinessException.conflict("METER_INACTIVE", "Meter " + meterId + " is deactivated");
        }
        meter.setMeterType(request.meterType());
        meter.setSubscribedPower(request.subscribedPower());
        meter.setInstalledAt(request.installedAt());
        return MeterResponse.from(meter);
    }

    /** The meter is kept, because past consumption refers to it. Calling it twice changes nothing. */
    @Transactional
    public void deactivate(Long householdId, Long meterId) {
        requireMeter(householdId, meterId).setStatus(MeterStatus.INACTIVE);
    }

    private Household requireHousehold(Long householdId) {
        return households.findById(householdId).orElseThrow(() -> BusinessException.notFound(
                "HOUSEHOLD_NOT_FOUND", "Household " + householdId + " does not exist"));
    }

    private ElectricityMeter requireMeter(Long householdId, Long meterId) {
        return meters.findByIdAndHouseholdId(meterId, householdId).orElseThrow(() -> BusinessException.notFound(
                "METER_NOT_FOUND", "Household " + householdId + " has no meter " + meterId));
    }

    private static BusinessException alreadyExists(String meterNumber) {
        return BusinessException.conflict("METER_ALREADY_EXISTS", "Meter " + meterNumber + " is already registered");
    }
}
