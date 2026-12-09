package tn.wattwise.ms5.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.wattwise.ms5.model.*;

import java.util.List;
import java.util.Optional;

public interface SimulationRepository extends MongoRepository<SavingsSimulation, String> {
    List<SavingsSimulation> findByHouseholdIdOrderByCreatedAtDesc(String householdId);
    void deleteByHouseholdId(String householdId);
}
