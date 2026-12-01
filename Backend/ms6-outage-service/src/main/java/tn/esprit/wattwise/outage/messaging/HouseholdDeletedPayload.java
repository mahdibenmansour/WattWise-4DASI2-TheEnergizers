package tn.esprit.wattwise.outage.messaging;

/** Data of the HouseholdDeleted event published by MS1: only the id of the deleted household. */
public record HouseholdDeletedPayload(Long householdId) {
}
