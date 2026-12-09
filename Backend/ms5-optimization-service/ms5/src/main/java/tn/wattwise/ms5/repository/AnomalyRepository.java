package tn.wattwise.ms5.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.wattwise.ms5.model.*;

import java.util.List;
import java.util.Optional;

public interface AnomalyRepository extends MongoRepository<ConsumptionAnomaly, String> {
    List<ConsumptionAnomaly> findByHouseholdIdOrderByDetectedAtDesc(String householdId);
    List<ConsumptionAnomaly> findByHouseholdIdAndStatusOrderByDetectedAtDesc(String householdId, AnomalyStatus status);
    Optional<ConsumptionAnomaly> findByIdAndHouseholdId(String id, String householdId);
    void deleteByHouseholdId(String householdId);
}
