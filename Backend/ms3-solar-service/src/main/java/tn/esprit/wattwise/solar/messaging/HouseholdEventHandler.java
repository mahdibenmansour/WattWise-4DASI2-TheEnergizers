package tn.esprit.wattwise.solar.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.wattwise.solar.service.HouseholdSyncService;

import java.time.Instant;

/** Applies MS1's events once. The change and the processed eventId are saved in the same transaction. */
@Slf4j
@Component
@RequiredArgsConstructor
public class HouseholdEventHandler {

    private final ProcessedEventRepository processed;
    private final HouseholdSyncService households;

    @Transactional
    public void handle(JsonNode event) {
        String eventId = event.path("eventId").asText("");
        String type = event.path("eventType").asText("");
        long householdId = event.path("payload").path("householdId").asLong(0);
        if (eventId.isBlank()) throw new IllegalArgumentException("Event without eventId");
        if (householdId <= 0) throw new IllegalArgumentException("payload.householdId is required");
        if (processed.existsById(eventId)) {
            log.info("Duplicate {} {} ignored", type, eventId);
            return;
        }
        switch (type) {
            // A household that registers a meter exists, so MeterRegistered is enough to know it
            case "HouseholdCreated", "MeterRegistered" -> households.register(householdId);
            case "HouseholdDeleted" -> households.delete(householdId);
            default -> throw new IllegalArgumentException("Unexpected eventType " + type);
        }
        processed.save(new ProcessedEvent(eventId, type, Instant.now()));
        log.info("{} {} applied", type, eventId);
    }
}
