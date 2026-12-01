package tn.esprit.wattwise.outage.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexed;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * A power cut reported by a household, stored as one document
 * in the MongoDB collection "outage_reports".
 */
@Document(collection = "outage_reports")
public class OutageReport {

    /** MongoDB ObjectId, generated automatically on insert. */
    @Id
    private String id;

    /**
     * Only the id of the household. Household data itself belongs to MS1,
     * so we never copy names or addresses here. Indexed because we filter on it.
     */
    @Indexed
    private Long householdId;

    /**
     * GPS position of the cut. GeoJSON order is x = longitude, y = latitude.
     * The 2dsphere index will let us find reports near a point (clustering by radius).
     */
    @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE)
    private GeoJsonPoint location;

    /** When the power went off. */
    private Instant startedAt;

    /** When the power came back (null while the cut is ACTIVE). */
    private Instant restoredAt;

    private OutageStatus status;

    /** Optional free text from the household (max 500 characters, checked in the request DTO). */
    private String comment;

    /** When the report was saved. */
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Long getHouseholdId() { return householdId; }
    public void setHouseholdId(Long householdId) { this.householdId = householdId; }

    public GeoJsonPoint getLocation() { return location; }
    public void setLocation(GeoJsonPoint location) { this.location = location; }

    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }

    public Instant getRestoredAt() { return restoredAt; }
    public void setRestoredAt(Instant restoredAt) { this.restoredAt = restoredAt; }

    public OutageStatus getStatus() { return status; }
    public void setStatus(OutageStatus status) { this.status = status; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
