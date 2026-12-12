package tn.esprit.wattwise.outage.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * Every 2 seconds, sends the events waiting in the outbox to the wattwise.events exchange,
 * then marks them as published. If RabbitMQ is down, it stops and tries again next time.
 * Not created when wattwise.messaging.enabled=false: events then wait in the outbox.
 */
@Component
@ConditionalOnProperty(name = "wattwise.messaging.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxEventRepository outbox;
    private final RabbitTemplate rabbitTemplate;

    public OutboxRelay(OutboxEventRepository outbox, RabbitTemplate rabbitTemplate) {
        this.outbox = outbox;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelay = 2000)
    public void publishPendingEvents() {
        for (OutboxEvent event : outbox.findByPublishedAtIsNullOrderByCreatedAtAsc()) {
            try {
                rabbitTemplate.send(RabbitMQConfig.EXCHANGE, event.getRoutingKey(), toMessage(event));
            } catch (AmqpException e) {
                log.warn("RabbitMQ unavailable, {} will be sent later: {}", event.getEventType(), e.getMessage());
                return; // keep the order: try again from this event on the next run
            }
            event.setPublishedAt(Instant.now());
            outbox.save(event);
            log.info("Published {} {} with routing key {}", event.getEventType(), event.getId(), event.getRoutingKey());
        }
    }

    /** JSON body, persistent (survives a RabbitMQ restart), messageId = eventId. */
    private Message toMessage(OutboxEvent event) {
        return MessageBuilder.withBody(event.getPayload().getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setContentEncoding(StandardCharsets.UTF_8.name())
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .setMessageId(event.getId())
                .setType(event.getEventType())
                .build();
    }
}
