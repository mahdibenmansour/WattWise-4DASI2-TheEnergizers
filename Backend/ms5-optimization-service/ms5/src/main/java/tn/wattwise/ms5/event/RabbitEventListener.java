package tn.wattwise.ms5.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "wattwise.events.enabled", havingValue = "true")
public class RabbitEventListener {

    private final EventHandler handler;
    private final ObjectMapper mapper;

    @RabbitListener(queues = {"ms5.consumption-calculated", "ms5.appliance-added",
            "ms5.solar-production-recorded", "ms5.outage-incident-updated",
            "ms5.service-completed", "ms5.household-deleted"})
    public void onMessage(Message message) throws IOException {
        handler.handle(mapper.readValue(message.getBody(), EventEnvelope.class));
    }
}
