package tn.wattwise.ms5.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.wattwise.ms5.exception.NotFoundException;
import tn.wattwise.ms5.model.Notification;
import tn.wattwise.ms5.model.NotificationType;
import tn.wattwise.ms5.repository.NotificationRepository;

import java.time.Instant;
import java.util.List;

/** Notifications module: kept separate so it can become its own service later. */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repository;

    public void notify(String householdId, NotificationType type, String title, String message,
                       String sourceType, String sourceId) {
        repository.save(Notification.builder()
                .householdId(householdId).type(type).title(title).message(message)
                .sourceType(sourceType).sourceId(sourceId)
                .read(false).createdAt(Instant.now())
                .build());
    }

    public List<Notification> list(String householdId, Boolean unreadOnly) {
        return Boolean.TRUE.equals(unreadOnly)
                ? repository.findByHouseholdIdAndReadOrderByCreatedAtDesc(householdId, false)
                : repository.findByHouseholdIdOrderByCreatedAtDesc(householdId);
    }

    public Notification setRead(String householdId, String id, boolean read) {
        Notification n = repository.findByIdAndHouseholdId(id, householdId)
                .orElseThrow(() -> new NotFoundException("Notification " + id + " not found"));
        n.setRead(read);
        return repository.save(n);
    }
}
