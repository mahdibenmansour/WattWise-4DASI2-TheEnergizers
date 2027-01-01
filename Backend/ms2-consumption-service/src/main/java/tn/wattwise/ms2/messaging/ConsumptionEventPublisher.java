package tn.wattwise.ms2.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.wattwise.ms2.model.ConsumptionRecord;

/**
 * Does not talk to RabbitMQ: it saves the event in the outbox table, in the caller's transaction.
 * OutboxRelay sends it a moment later, so an event is never lost nor sent for a rolled-back change.
 */
@Component
@RequiredArgsConstructor
public class ConsumptionEventPublisher {

    public static final String CONSUMPTION_CALCULATED = "ConsumptionCalculated";

    private final OutboxEventRepository outbox;
    private final ObjectMapper mapper;

    public void consumptionCalculated(ConsumptionRecord record) {
        var envelope = EventEnvelope.of(CONSUMPTION_CALCULATED, ConsumptionCalculatedPayload.from(record));
        OutboxEvent event = new OutboxEvent();
        event.setEventId(envelope.eventId().toString());
        event.setEventType(envelope.eventType());
        event.setRoutingKey(RabbitMQConfig.CONSUMPTION_CALCULATED_KEY);
        event.setCreatedAt(envelope.occurredAt());
        try {
            event.setBody(mapper.writeValueAsString(envelope));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not convert event to JSON", e);
        }
        outbox.save(event);
    }
}
