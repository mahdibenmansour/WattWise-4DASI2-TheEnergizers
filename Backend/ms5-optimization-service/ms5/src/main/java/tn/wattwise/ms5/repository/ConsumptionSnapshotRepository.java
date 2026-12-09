package tn.wattwise.ms5.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.wattwise.ms5.model.*;

import java.util.List;
import java.util.Optional;

public interface ConsumptionSnapshotRepository extends MongoRepository<ConsumptionSnapshot, String> {
    List<ConsumptionSnapshot> findByHouseholdIdOrderByPeriodStartDesc(String householdId);
    boolean existsByHouseholdId(String householdId);
    void deleteByHouseholdId(String householdId);
}
