package tn.esprit.wattwise.household.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

/** Every 2 seconds, sends the waiting events in order. If RabbitMQ is down they stay in the outbox. */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "wattwise.messaging.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelay {

    private final OutboxEventRepository outbox;
    private final RabbitTemplate rabbit;

    @Scheduled(fixedDelay = 2000)
    public void publishPendingEvents() {
        for (OutboxEvent event : outbox.findTop100ByPublishedAtIsNullOrderByIdAsc()) {
            try {
                rabbit.invoke(channel -> {
                    channel.send(RabbitMQConfig.EXCHANGE, event.getRoutingKey(), toMessage(event));
                    channel.waitForConfirmsOrDie(5000); // RabbitMQ says it has stored the message
                    return null;
                });
            } catch (AmqpException e) {
                log.warn("RabbitMQ unavailable, {} will be sent later: {}", event.getEventType(), e.getMessage());
                return; // keep the order: start again from this event next time
            }
            event.setPublishedAt(Instant.now());
            outbox.save(event);
            log.info("Published {} {}", event.getEventType(), event.getEventId());
        }
    }

    private static Message toMessage(OutboxEvent event) {
        return MessageBuilder.withBody(event.getBody().getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setContentEncoding(StandardCharsets.UTF_8.name())
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .setMessageId(event.getEventId())
                .setType(event.getEventType())
                .build();
    }
}
