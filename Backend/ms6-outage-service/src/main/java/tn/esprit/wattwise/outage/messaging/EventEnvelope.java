package tn.esprit.wattwise.outage.messaging;

import java.time.Instant;
import java.util.UUID;

/**
 * Common shape of every WattWise event (team rule):
 * a unique eventId (to detect duplicates), a type, a version (so the event can evolve),
 * the time it happened, and the business data in "payload".
 */
public record EventEnvelope<T>(
        UUID eventId,
        String eventType,
        int version,
        Instant occurredAt,
        T payload
) {

    /** Creates a new envelope with a fresh eventId and the current time. */
    public static <T> EventEnvelope<T> of(String eventType, T payload) {
        return new EventEnvelope<>(UUID.randomUUID(), eventType, 1, Instant.now(), payload);
    }
}
