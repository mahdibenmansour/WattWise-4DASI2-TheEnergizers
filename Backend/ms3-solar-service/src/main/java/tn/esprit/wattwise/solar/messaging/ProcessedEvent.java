package tn.esprit.wattwise.solar.messaging;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** eventIds already handled: RabbitMQ may deliver the same message twice. */
@Entity
@Table(name = "processed_events")
@Getter @NoArgsConstructor @AllArgsConstructor
public class ProcessedEvent {

    @Id
    @Column(length = 36)
    private String eventId;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false)
    private Instant processedAt;
}
