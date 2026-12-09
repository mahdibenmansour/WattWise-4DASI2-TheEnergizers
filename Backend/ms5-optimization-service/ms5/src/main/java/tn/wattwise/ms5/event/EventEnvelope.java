package tn.wattwise.ms5.event;

import com.fasterxml.jackson.databind.JsonNode;

/** The common envelope of every WattWise event. */
public record EventEnvelope(String eventId, String eventType, Integer version, String occurredAt, JsonNode payload) {
}
