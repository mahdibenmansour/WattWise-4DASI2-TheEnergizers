package tn.esprit.wattwise.household.messaging;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** An event waiting to be sent to RabbitMQ. The numeric id keeps the order in which events happened. */
@Entity
@Table(name = "outbox_events", indexes = @Index(name = "idx_outbox_published", columnList = "publishedAt"))
@Getter @Setter @NoArgsConstructor
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 36)
    private String eventId;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false)
    private String routingKey;

    /** The whole envelope as JSON. */
    @Column(nullable = false, length = 4000)
    private String body;

    @Column(nullable = false)
    private Instant createdAt;

    /** Null until RabbitMQ confirmed it. */
    private Instant publishedAt;
}
