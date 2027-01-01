package tn.esprit.wattwise.household.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * For every MS1 event (HouseholdCreated, MeterRegistered, ApplianceAdded, HouseholdDeleted).
 * Saves the event in the outbox table, in the caller's transaction; OutboxRelay sends it to RabbitMQ.
 */
@Component
@RequiredArgsConstructor
public class EventPublisher {

    private final OutboxEventRepository outbox;
    private final ObjectMapper mapper;

    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(String eventType, String routingKey, Object payload) {
        var envelope = EventEnvelope.of(eventType, payload);
        OutboxEvent event = new OutboxEvent();
        event.setEventId(envelope.eventId().toString());
        event.setEventType(eventType);
        event.setRoutingKey(routingKey);
        event.setCreatedAt(envelope.occurredAt());
        try {
            event.setBody(mapper.writeValueAsString(envelope));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not convert event to JSON", e);
        }
        outbox.save(event);
    }
}
