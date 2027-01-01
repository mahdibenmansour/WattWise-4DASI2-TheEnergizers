package tn.wattwise.ms2.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Receives MS1's events. An exception = 3 attempts, then the dead-letter queue. */
@Component
@RequiredArgsConstructor
public class HouseholdEventListener {

    private final HouseholdEventHandler handler;
    private final ObjectMapper mapper;

    @RabbitListener(queues = {RabbitMQConfig.METER_REGISTERED_QUEUE, RabbitMQConfig.HOUSEHOLD_DELETED_QUEUE})
    public void onMessage(Message message) throws IOException {
        handler.handle(mapper.readTree(message.getBody()));
    }
}
