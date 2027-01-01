package tn.esprit.wattwise.household.messaging;

import java.time.Instant;
import java.util.UUID;

/** Common shape of every WattWise event. */
public record EventEnvelope<T>(UUID eventId, String eventType, int version, Instant occurredAt, String source, T payload) {

    public static <T> EventEnvelope<T> of(String eventType, T payload) {
        return new EventEnvelope<>(UUID.randomUUID(), eventType, 1, Instant.now(), "ms1-household-service", payload);
    }
}
