package tn.esprit.wattwise.household.messaging;

/** Contract: contracts/events/meter-registered.v1.json (read by MS2). */
public record MeterRegisteredPayload(Long householdId, Long meterId) {
}
