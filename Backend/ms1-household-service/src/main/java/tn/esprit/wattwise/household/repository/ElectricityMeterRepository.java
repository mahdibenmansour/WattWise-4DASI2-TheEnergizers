package tn.esprit.wattwise.household.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.wattwise.household.model.ElectricityMeter;

import java.util.List;
import java.util.Optional;

public interface ElectricityMeterRepository extends JpaRepository<ElectricityMeter, Long> {

    boolean existsByMeterNumber(String meterNumber);

    List<ElectricityMeter> findByHouseholdIdOrderById(Long householdId);

    Optional<ElectricityMeter> findByIdAndHouseholdId(Long id, Long householdId);
}
