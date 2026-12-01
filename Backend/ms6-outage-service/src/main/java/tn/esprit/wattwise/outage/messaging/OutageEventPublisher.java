package tn.esprit.wattwise.outage.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import tn.esprit.wattwise.outage.model.OutageReport;

import java.time.Instant;

/**
 * Called by the service after each change to a report. It does NOT talk to RabbitMQ:
 * it builds the event and saves it in the outbox. OutboxRelay sends it a moment later.
 */
@Component
public class OutageEventPublisher {

    public static final String OUTAGE_INCIDENT_UPDATED = "OutageIncidentUpdated";

    private final OutboxEventRepository outbox;
    private final ObjectMapper objectMapper;

    public OutageEventPublisher(OutboxEventRepository outbox, ObjectMapper objectMapper) {
        this.outbox = outbox;
        this.objectMapper = objectMapper;
    }

    /** @param action CREATED, UPDATED, RESTORED or DELETED */
    public void outageIncidentUpdated(OutageReport report, String action) {
        EventEnvelope<OutageIncidentPayload> envelope =
                EventEnvelope.of(OUTAGE_INCIDENT_UPDATED, OutageIncidentPayload.from(report, action));

        OutboxEvent event = new OutboxEvent();
        event.setId(envelope.eventId().toString());
        event.setEventType(envelope.eventType());
        event.setRoutingKey(RabbitMQConfig.OUTAGE_INCIDENT_UPDATED_KEY);
        event.setPayload(toJson(envelope));
        event.setCreatedAt(Instant.now());
        outbox.save(event);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not convert event to JSON", e);
        }
    }
}
