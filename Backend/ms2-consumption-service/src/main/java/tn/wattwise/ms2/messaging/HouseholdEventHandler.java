package tn.wattwise.ms2.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.wattwise.ms2.service.HouseholdSyncService;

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
        if (eventId.isBlank()) throw new IllegalArgumentException("Event without eventId");
        if (processed.existsById(eventId)) {
            log.info("Duplicate {} {} ignored", type, eventId);
            return;
        }
        JsonNode payload = event.path("payload");
        switch (type) {
            case "MeterRegistered" -> households.registerMeter(id(payload, "householdId"), id(payload, "meterId"));
            case "HouseholdDeleted" -> households.deleteHousehold(id(payload, "householdId"));
            default -> throw new IllegalArgumentException("Unexpected eventType " + type);
        }
        processed.save(new ProcessedEvent(eventId, type, Instant.now()));
        log.info("{} {} applied", type, eventId);
    }

    private static Long id(JsonNode payload, String field) {
        long value = payload.path(field).asLong(0);
        if (value <= 0) throw new IllegalArgumentException("payload." + field + " is required");
        return value;
    }
}
