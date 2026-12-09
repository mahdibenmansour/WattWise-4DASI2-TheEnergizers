package tn.wattwise.ms5.event;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;
import tn.wattwise.ms5.model.*;
import tn.wattwise.ms5.repository.*;
import tn.wattwise.ms5.service.AnalysisService;
import tn.wattwise.ms5.service.NotificationService;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Applies incoming events. Used by the RabbitMQ listener and by the test endpoint. */
@Service
@RequiredArgsConstructor
public class EventHandler {

    private static final Logger log = LoggerFactory.getLogger(EventHandler.class);

    public static final List<String> TYPES = List.of("ConsumptionCalculated", "ApplianceAdded",
            "SolarProductionRecorded", "OutageIncidentUpdated", "ServiceCompleted", "HouseholdDeleted");

    private final MongoTemplate mongo;
    private final ProcessedEventRepository processed;
    private final ConsumptionSnapshotRepository snapshots;
    private final ApplianceRefRepository appliances;
    private final SolarSnapshotRepository solar;
    private final AnomalyRepository anomalies;
    private final RecommendationRepository recommendations;
    private final SimulationRepository simulations;
    private final PlanRepository plans;
    private final NotificationRepository notificationRepository;
    private final ForecastCacheRepository forecastCache;
    private final AnalysisService analysis;
    private final NotificationService notifications;

    /** @return false when this eventId was already processed. */
    public boolean handle(EventEnvelope event) {
        if (event == null || isBlank(event.eventId()) || isBlank(event.eventType()) || event.payload() == null) {
            throw new IllegalArgumentException("eventId, eventType and payload are required");
        }
        if (!TYPES.contains(event.eventType())) {
            throw new IllegalArgumentException("Unknown eventType " + event.eventType());
        }
        try {
            // insert (not save) fails if the id exists: this is the duplicate check
            mongo.insert(new ProcessedEvent(event.eventId(), Instant.now()));
        } catch (DuplicateKeyException e) {
            log.info("Event {} already processed, ignored", event.eventId());
            return false;
        }
        try {
            apply(event.eventType(), event.payload());
        } catch (RuntimeException e) {
            processed.deleteById(event.eventId()); // allow the retry
            throw e;
        }
        return true;
    }

    private void apply(String type, JsonNode p) {
        switch (type) {
            case "ConsumptionCalculated" -> {
                String householdId = text(p, "householdId");
                LocalDate start = date(p, "periodStart");
                ConsumptionSnapshot snapshot = snapshots.save(ConsumptionSnapshot.builder()
                        .id(householdId + ":" + start)
                        .householdId(householdId)
                        .meterId(p.path("meterId").asText(null))
                        .periodStart(start)
                        .periodEnd(date(p, "periodEnd"))
                        .consumedKwh(number(p, "consumedKwh"))
                        .build());
                analysis.analyse(snapshot);
            }
            case "ApplianceAdded" -> appliances.save(new ApplianceRef(text(p, "applianceId"),
                    text(p, "householdId"), text(p, "category"), number(p, "powerWatts")));
            case "SolarProductionRecorded" -> {
                String householdId = text(p, "householdId");
                LocalDate day = date(p, "recordDate");
                solar.save(SolarSnapshot.builder()
                        .id(householdId + ":" + day).householdId(householdId).recordDate(day)
                        .producedKwh(number(p, "producedKwh"))
                        .selfConsumedKwh(number(p, "selfConsumedKwh"))
                        .build());
            }
            case "OutageIncidentUpdated" -> {
                String incidentId = text(p, "incidentId");
                String status = text(p, "status");
                p.path("householdIds").forEach(h -> notifications.notify(h.asText(),
                        NotificationType.OUTAGE_ALERT, "Power cut update",
                        "Incident status: " + status, "OutageIncident", incidentId));
            }
            case "ServiceCompleted" -> notifications.notify(text(p, "householdId"),
                    NotificationType.SERVICE_FOLLOW_UP, "Service completed",
                    "Compare your next readings to confirm the improvement.",
                    "Service", p.path("serviceId").asText(null));
            case "HouseholdDeleted" -> deleteHousehold(text(p, "householdId"));
            default -> throw new IllegalArgumentException("Unknown eventType " + type);
        }
    }

    private void deleteHousehold(String householdId) {
        snapshots.deleteByHouseholdId(householdId);
        appliances.deleteByHouseholdId(householdId);
        solar.deleteByHouseholdId(householdId);
        anomalies.deleteByHouseholdId(householdId);
        recommendations.deleteByHouseholdId(householdId);
        simulations.deleteByHouseholdId(householdId);
        plans.deleteByHouseholdId(householdId);
        notificationRepository.deleteByHouseholdId(householdId);
        forecastCache.deleteById(householdId);
    }

    private static String text(JsonNode payload, String field) {
        String value = payload.path(field).asText("");
        if (value.isBlank()) throw new IllegalArgumentException("payload." + field + " is required");
        return value;
    }

    private static LocalDate date(JsonNode payload, String field) {
        try {
            return LocalDate.parse(text(payload, field));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("payload." + field + " must be a date like 2026-12-01");
        }
    }

    private static double number(JsonNode payload, String field) {
        JsonNode node = payload.path(field);
        if (!node.isNumber() || node.asDouble() < 0) {
            throw new IllegalArgumentException("payload." + field + " must be a positive number");
        }
        return node.asDouble();
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
