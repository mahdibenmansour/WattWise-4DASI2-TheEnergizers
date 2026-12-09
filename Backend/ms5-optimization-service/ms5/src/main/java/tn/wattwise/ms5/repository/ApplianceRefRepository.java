package tn.wattwise.ms5.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.wattwise.ms5.model.*;

import java.util.List;
import java.util.Optional;

public interface ApplianceRefRepository extends MongoRepository<ApplianceRef, String> {
    List<ApplianceRef> findByHouseholdId(String householdId);
    boolean existsByHouseholdId(String householdId);
    void deleteByHouseholdId(String householdId);
}
