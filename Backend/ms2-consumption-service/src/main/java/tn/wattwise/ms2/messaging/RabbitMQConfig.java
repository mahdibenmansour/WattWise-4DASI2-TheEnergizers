package tn.wattwise.ms2.messaging;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ objects of MS2, created at startup if missing.
 *
 *   MS2 --consumption.calculated--> [wattwise.events] --> queues of MS4 and MS5
 *   MS1 --meter.registered-------->  [wattwise.events] --> ms2.meter-registered
 *   MS1 --household.deleted------->  [wattwise.events] --> ms2.household-deleted
 *   after 3 failures: [wattwise.events.dlx] --> <queue>.dlq
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "wattwise.events";
    /** Same dead-letter exchange as MS6. */
    public static final String DEAD_LETTER_EXCHANGE = "wattwise.events.dlx";

    public static final String CONSUMPTION_CALCULATED_KEY = "consumption.calculated";
    public static final String METER_REGISTERED_QUEUE = "ms2.meter-registered";
    public static final String HOUSEHOLD_DELETED_QUEUE = "ms2.household-deleted";

    @Bean
    public Declarables ms2Declarables() {
        TopicExchange events = new TopicExchange(EXCHANGE, true, false);
        TopicExchange deadLetters = new TopicExchange(DEAD_LETTER_EXCHANGE, true, false);
        Queue meterRegistered = queue(METER_REGISTERED_QUEUE);
        Queue householdDeleted = queue(HOUSEHOLD_DELETED_QUEUE);
        Queue meterRegisteredDlq = QueueBuilder.durable(METER_REGISTERED_QUEUE + ".dlq").build();
        Queue householdDeletedDlq = QueueBuilder.durable(HOUSEHOLD_DELETED_QUEUE + ".dlq").build();
        return new Declarables(events, deadLetters, meterRegistered, householdDeleted, meterRegisteredDlq, householdDeletedDlq,
                BindingBuilder.bind(meterRegistered).to(events).with("meter.registered"),
                BindingBuilder.bind(householdDeleted).to(events).with("household.deleted"),
                BindingBuilder.bind(meterRegisteredDlq).to(deadLetters).with(METER_REGISTERED_QUEUE),
                BindingBuilder.bind(householdDeletedDlq).to(deadLetters).with(HOUSEHOLD_DELETED_QUEUE));
    }

    private static Queue queue(String name) {
        return QueueBuilder.durable(name)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE).deadLetterRoutingKey(name).build();
    }
}
