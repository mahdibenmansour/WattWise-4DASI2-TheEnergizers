package tn.esprit.wattwise.solar.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.esprit.wattwise.solar.model.ProductionRecord;

/**
 * Does not talk to RabbitMQ: it saves the event in the outbox table, in the caller's transaction.
 * OutboxRelay sends it a moment later, so an event is never lost nor sent for a rolled-back change.
 */
@Component
@RequiredArgsConstructor
public class SolarEventPublisher {

    private final OutboxEventRepository outbox;
    private final ObjectMapper mapper;

    public void productionRecorded(ProductionRecord record) {
        var envelope = EventEnvelope.of("SolarProductionRecorded", SolarProductionRecordedPayload.from(record));
        OutboxEvent event = new OutboxEvent();
        event.setEventId(envelope.eventId().toString());
        event.setEventType(envelope.eventType());
        event.setRoutingKey(RabbitMQConfig.PRODUCTION_RECORDED_KEY);
        event.setCreatedAt(envelope.occurredAt());
        try {
            event.setBody(mapper.writeValueAsString(envelope));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not convert event to JSON", e);
        }
        outbox.save(event);
    }
}
