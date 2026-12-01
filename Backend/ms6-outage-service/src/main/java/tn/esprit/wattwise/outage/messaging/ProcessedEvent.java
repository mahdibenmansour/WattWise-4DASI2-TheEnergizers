package tn.esprit.wattwise.outage.messaging;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Remembers the eventIds MS6 has already handled (collection "processed_events").
 * RabbitMQ delivers "at least once", so the same message can arrive twice;
 * with this record, the second copy is ignored.
 */
@Document(collection = "processed_events")
public class ProcessedEvent {

    @Id
    private String eventId;

    private String eventType;

    private Instant processedAt;

    public ProcessedEvent() {
    }

    public ProcessedEvent(String eventId, String eventType, Instant processedAt) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.processedAt = processedAt;
    }

    public String getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public Instant getProcessedAt() { return processedAt; }
}
