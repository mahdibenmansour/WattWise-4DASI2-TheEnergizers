package tn.esprit.wattwise.outage.messaging;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Transactional outbox: an event waiting to be sent to RabbitMQ, stored in MongoDB
 * (collection "outbox_events"). The service only writes here; OutboxRelay sends it.
 * If RabbitMQ is down, the event simply waits here and leaves later: nothing is lost.
 */
@Document(collection = "outbox_events")
public class OutboxEvent {

    /** Same value as the eventId inside the envelope. */
    @Id
    private String id;

    private String eventType;

    private String routingKey;

    /** The whole envelope, already converted to JSON. */
    private String payload;

    private Instant createdAt;

    /** Null until the relay has sent it. Indexed because the relay searches on it. */
    @Indexed
    private Instant publishedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public String getRoutingKey() { return routingKey; }
    public void setRoutingKey(String routingKey) { this.routingKey = routingKey; }

    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
}
