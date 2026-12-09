package tn.wattwise.ms5.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.wattwise.ms5.model.*;

import java.util.List;
import java.util.Optional;

public interface RecommendationRepository extends MongoRepository<EnergyRecommendation, String> {
    List<EnergyRecommendation> findByHouseholdIdOrderByCreatedAtDesc(String householdId);
    Optional<EnergyRecommendation> findByIdAndHouseholdId(String id, String householdId);
    void deleteByHouseholdId(String householdId);
}
