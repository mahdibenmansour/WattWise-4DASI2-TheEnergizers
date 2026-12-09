package tn.wattwise.ms5.event;

import org.springframework.amqp.core.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/** One queue per event type, bound to the wattwise.events exchange, plus a dead-letter queue. */
@Configuration
@ConditionalOnProperty(name = "wattwise.events.enabled", havingValue = "true")
public class RabbitConfig {

    static final String EXCHANGE = "wattwise.events";
    static final String DEAD_LETTER_QUEUE = "ms5.dead-letter";

    @Bean
    Declarables ms5Declarables() {
        TopicExchange exchange = new TopicExchange(EXCHANGE);
        List<Declarable> items = new ArrayList<>();
        items.add(exchange);
        items.add(QueueBuilder.durable(DEAD_LETTER_QUEUE).build());
        for (String type : EventHandler.TYPES) {
            Queue queue = QueueBuilder.durable(queueName(type))
                    .deadLetterExchange("")
                    .deadLetterRoutingKey(DEAD_LETTER_QUEUE)
                    .build();
            items.add(queue);
            items.add(BindingBuilder.bind(queue).to(exchange).with(type));
        }
        return new Declarables(items);
    }

    /** ConsumptionCalculated -> ms5.consumption-calculated */
    static String queueName(String eventType) {
        return "ms5." + eventType.replaceAll("([a-z])([A-Z])", "$1-$2").toLowerCase();
    }
}
