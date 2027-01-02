package tn.esprit.wattwise.solar.messaging;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ objects of MS3, created at startup if missing.
 *
 *   MS3 --solar.production-recorded--> [wattwise.events] --> queue of MS5
 *   MS1 --household.created---------\
 *   MS1 --meter.registered-----------> [wattwise.events] --> ms3.household-events
 *   MS1 --household.deleted---------/
 *   after 3 failures: [wattwise.events.dlx] --> ms3.household-events.dlq
 *
 * One queue for the three household events, so they are handled in the order they happened.
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "wattwise.events";
    public static final String DEAD_LETTER_EXCHANGE = "wattwise.events.dlx";
    public static final String PRODUCTION_RECORDED_KEY = "solar.production-recorded";
    public static final String HOUSEHOLD_QUEUE = "ms3.household-events";

    @Bean
    public Declarables ms3Declarables() {
        TopicExchange events = new TopicExchange(EXCHANGE, true, false);
        TopicExchange deadLetters = new TopicExchange(DEAD_LETTER_EXCHANGE, true, false);
        Queue households = QueueBuilder.durable(HOUSEHOLD_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE).deadLetterRoutingKey(HOUSEHOLD_QUEUE).build();
        Queue householdsDlq = QueueBuilder.durable(HOUSEHOLD_QUEUE + ".dlq").build();
        return new Declarables(events, deadLetters, households, householdsDlq,
                BindingBuilder.bind(households).to(events).with("household.created"),
                BindingBuilder.bind(households).to(events).with("meter.registered"),
                BindingBuilder.bind(households).to(events).with("household.deleted"),
                BindingBuilder.bind(householdsDlq).to(deadLetters).with(HOUSEHOLD_QUEUE));
    }
}
