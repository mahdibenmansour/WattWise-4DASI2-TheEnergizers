package tn.esprit.wattwise.outage.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/**
 * JSON body sent by the client to create (POST) or update (PUT) a report.
 * The annotations are checked automatically because the controller uses @Valid;
 * if one fails, the client gets a 400 Bad Request.
 * The client sends plain latitude/longitude; the service turns them into a GeoJSON point.
 */
public record OutageReportRequest(

        @NotNull(message = "householdId is required")
        @Positive(message = "householdId must be positive")
        Long householdId,

        @NotNull(message = "latitude is required")
        @DecimalMin(value = "-90.0", message = "latitude must be between -90 and 90")
        @DecimalMax(value = "90.0", message = "latitude must be between -90 and 90")
        Double latitude,

        @NotNull(message = "longitude is required")
        @DecimalMin(value = "-180.0", message = "longitude must be between -180 and 180")
        @DecimalMax(value = "180.0", message = "longitude must be between -180 and 180")
        Double longitude,

        /* Optional: when missing, the service uses "now" (POST) or keeps the old value (PUT). */
        @PastOrPresent(message = "startedAt cannot be in the future")
        Instant startedAt,

        @Size(max = 500, message = "comment must be at most 500 characters")
        String comment
) {
}
