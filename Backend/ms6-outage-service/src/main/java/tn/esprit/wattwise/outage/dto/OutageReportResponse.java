package tn.esprit.wattwise.outage.dto;

import tn.esprit.wattwise.outage.model.OutageReport;
import tn.esprit.wattwise.outage.model.OutageStatus;

import java.time.Instant;

/**
 * JSON returned to the client. We never return the MongoDB document directly,
 * so the API stays stable even if the database model changes.
 */
public record OutageReportResponse(
        String id,
        Long householdId,
        Double latitude,
        Double longitude,
        Instant startedAt,
        Instant restoredAt,
        OutageStatus status,
        String comment,
        Instant createdAt
) {

    /** Converts a stored document into the response sent to the client. */
    public static OutageReportResponse from(OutageReport report) {
        return new OutageReportResponse(
                report.getId(),
                report.getHouseholdId(),
                report.getLocation().getY(),   // y = latitude
                report.getLocation().getX(),   // x = longitude
                report.getStartedAt(),
                report.getRestoredAt(),
                report.getStatus(),
                report.getComment(),
                report.getCreatedAt()
        );
    }
}
