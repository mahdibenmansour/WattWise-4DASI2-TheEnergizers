package tn.wattwise.ms5.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.wattwise.ms5.model.*;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    List<Notification> findByHouseholdIdOrderByCreatedAtDesc(String householdId);
    List<Notification> findByHouseholdIdAndReadOrderByCreatedAtDesc(String householdId, boolean read);
    Optional<Notification> findByIdAndHouseholdId(String id, String householdId);
    void deleteByHouseholdId(String householdId);
}
