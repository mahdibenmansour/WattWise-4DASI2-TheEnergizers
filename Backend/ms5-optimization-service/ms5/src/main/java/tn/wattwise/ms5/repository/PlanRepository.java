package tn.wattwise.ms5.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.wattwise.ms5.model.*;

import java.util.List;
import java.util.Optional;

public interface PlanRepository extends MongoRepository<EnergySavingPlan, String> {
    List<EnergySavingPlan> findByHouseholdId(String householdId);
    void deleteByHouseholdId(String householdId);
}
