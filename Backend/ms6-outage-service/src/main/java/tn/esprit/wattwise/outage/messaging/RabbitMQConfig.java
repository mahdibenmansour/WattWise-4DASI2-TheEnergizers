package tn.esprit.wattwise.outage.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the RabbitMQ objects MS6 needs. Spring creates them in RabbitMQ
 * at startup if they do not exist yet (declaring them again is harmless).
 *
 *   MS6 ──outage.incident.updated──► [wattwise.events] ──► (MS5's queue)
 *   MS1 ──household.deleted────────► [wattwise.events] ──► ms6.household-deleted ──► MS6
 *                                                              │ fails 3 times
 *                                                              ▼
 *                                   [wattwise.events.dlx] ──► ms6.household-deleted.dlq
 */
@Configuration
public class RabbitMQConfig {

    /** Shared topic exchange of the whole project. */
    public static final String EXCHANGE = "wattwise.events";
    /** Dead-letter exchange: rejected messages are sent here instead of being lost. */
    public static final String DEAD_LETTER_EXCHANGE = "wattwise.events.dlx";

    /** Routing key of the event MS6 publishes. */
    public static final String OUTAGE_INCIDENT_UPDATED_KEY = "outage.incident.updated";
    /** Routing key of the MS1 event MS6 listens to. */
    public static final String HOUSEHOLD_DELETED_KEY = "household.deleted";

    /** MS6's own queue: every consumer owns its queue. */
    public static final String HOUSEHOLD_DELETED_QUEUE = "ms6.household-deleted";
    public static final String HOUSEHOLD_DELETED_DLQ = "ms6.household-deleted.dlq";

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE, true, false); // durable, not auto-deleted
    }

    @Bean
    public TopicExchange deadLetterExchange() {
        return new TopicExchange(DEAD_LETTER_EXCHANGE, true, false);
    }

    /** Durable queue; rejected messages go to the DLX with the queue name as routing key. */
    @Bean
    public Queue householdDeletedQueue() {
        return QueueBuilder.durable(HOUSEHOLD_DELETED_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(HOUSEHOLD_DELETED_QUEUE)
                .build();
    }

    @Bean
    public Queue householdDeletedDeadLetterQueue() {
        return QueueBuilder.durable(HOUSEHOLD_DELETED_DLQ).build();
    }

    /** "Send me every household.deleted event published on wattwise.events." */
    @Bean
    public Binding householdDeletedBinding() {
        return BindingBuilder.bind(householdDeletedQueue()).to(eventsExchange()).with(HOUSEHOLD_DELETED_KEY);
    }

    /** Only MS6's own rejected messages reach MS6's dead-letter queue. */
    @Bean
    public Binding householdDeletedDeadLetterBinding() {
        return BindingBuilder.bind(householdDeletedDeadLetterQueue()).to(deadLetterExchange())
                .with(HOUSEHOLD_DELETED_QUEUE);
    }
}
