package tn.wattwise.ms5.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
import tn.wattwise.ms5.event.EventEnvelope;
import tn.wattwise.ms5.event.EventHandler;

import java.util.Map;

/** Stands in for RabbitMQ while testing alone. Disabled by wattwise.dev-endpoints=false. */
@RestController
@RequestMapping("/api/v1/assistant/dev/events")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "wattwise.dev-endpoints", havingValue = "true")
@Tag(name = "Development only")
public class DevEventController {

    private final EventHandler handler;

    @Operation(summary = "Inject an event as if it came from RabbitMQ")
    @PostMapping
    public Map<String, Boolean> publish(@RequestBody EventEnvelope event) {
        return Map.of("processed", handler.handle(event));
    }
}
