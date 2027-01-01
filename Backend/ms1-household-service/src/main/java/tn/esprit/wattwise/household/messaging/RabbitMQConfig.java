package tn.esprit.wattwise.household.messaging;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** MS1 only publishes: it declares the shared exchange, and each consumer declares its own queues. */
@Configuration
@EnableScheduling
public class RabbitMQConfig {

    public static final String EXCHANGE = "wattwise.events";

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }
}
