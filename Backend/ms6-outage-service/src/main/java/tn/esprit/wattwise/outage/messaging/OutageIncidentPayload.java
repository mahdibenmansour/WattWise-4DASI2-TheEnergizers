package tn.esprit.wattwise.outage.messaging;

import tn.esprit.wattwise.outage.model.OutageReport;
import tn.esprit.wattwise.outage.model.OutageStatus;

import java.time.Instant;

/**
 * Data of the OutageIncidentUpdated event, read by MS5 (alerts and recommendations).
 * For now one incident = one report; grouping nearby reports comes later.
 *
 * @param action what happened: CREATED, UPDATED, RESTORED or DELETED
 */
public record OutageIncidentPayload(
        String reportId,
        Long householdId,
        Double latitude,
        Double longitude,
        OutageStatus status,
        String action,
        Instant startedAt,
        Instant restoredAt
) {

    public static OutageIncidentPayload from(OutageReport report, String action) {
        return new OutageIncidentPayload(
                report.getId(),
                report.getHouseholdId(),
                report.getLocation().getY(),   // y = latitude
                report.getLocation().getX(),   // x = longitude
                report.getStatus(),
                action,
                report.getStartedAt(),
                report.getRestoredAt()
        );
    }
}
