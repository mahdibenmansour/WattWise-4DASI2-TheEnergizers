package tn.wattwise.ms5.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.wattwise.ms5.dto.NotificationUpdate;
import tn.wattwise.ms5.model.Notification;
import tn.wattwise.ms5.service.AdviceService;
import tn.wattwise.ms5.service.NotificationService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/assistant/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications")
public class NotificationController {

    private final NotificationService service;
    private final AdviceService advice;

    @Operation(summary = "Notifications of a household")
    @GetMapping("/{householdId}")
    public List<Notification> list(@PathVariable String householdId,
                                   @RequestParam(required = false) Boolean unread) {
        List<Notification> result = service.list(householdId, unread);
        if (result.isEmpty()) advice.requireKnownHousehold(householdId);
        return result;
    }

    @Operation(summary = "Mark a notification read or unread")
    @PatchMapping("/{householdId}/{notificationId}")
    public Notification update(@PathVariable String householdId, @PathVariable String notificationId,
                               @Valid @RequestBody NotificationUpdate update) {
        return service.setRead(householdId, notificationId, update.read());
    }
}
