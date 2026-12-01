package tn.esprit.wattwise.outage.messaging;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.wattwise.outage.model.OutageReport;
import tn.esprit.wattwise.outage.repository.OutageReportRepository;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

/**
 * Listens to MS1's HouseholdDeleted event on MS6's queue "ms6.household-deleted".
 * Business rule (from the design): MS6 keeps the reports, so outage history stays correct,
 * but removes the link to the deleted household (householdId becomes null).
 *
 * If something goes wrong, Spring retries 3 times, then the message goes to the dead-letter queue.
 */
@Component
public class HouseholdDeletedListener {

    private static final Logger log = LoggerFactory.getLogger(HouseholdDeletedListener.class);
    private static final String HOUSEHOLD_DELETED = "HouseholdDeleted";

    private final OutageReportRepository reports;
    private final ProcessedEventRepository processedEvents;
    private final ObjectMapper objectMapper;

    public HouseholdDeletedListener(OutageReportRepository reports,
                                    ProcessedEventRepository processedEvents,
                                    ObjectMapper objectMapper) {
        this.reports = reports;
        this.processedEvents = processedEvents;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitMQConfig.HOUSEHOLD_DELETED_QUEUE)
    public void onHouseholdDeleted(Message message) throws IOException {
        // 1. Read the JSON envelope (an invalid message throws -> retried, then dead-lettered)
        EventEnvelope<HouseholdDeletedPayload> event = objectMapper.readValue(
                message.getBody(), new TypeReference<EventEnvelope<HouseholdDeletedPayload>>() { });
        if (event.eventId() == null || event.payload() == null || event.payload().householdId() == null) {
            throw new IllegalArgumentException("HouseholdDeleted event without eventId or householdId");
        }
        String eventId = event.eventId().toString();

        // 2. Duplicate? We already handled this eventId, so we do nothing.
        if (processedEvents.existsById(eventId)) {
            log.info("Duplicate HouseholdDeleted {} ignored", eventId);
            return;
        }

        // 3. Anonymise the household's reports
        Long householdId = event.payload().householdId();
        List<OutageReport> householdReports = reports.findByHouseholdIdOrderByStartedAtDesc(householdId);
        householdReports.forEach(report -> report.setHouseholdId(null));
        reports.saveAll(householdReports);

        // 4. Remember the eventId. If we crash before this line, the message comes back
        //    and step 3 runs again, which is harmless (the reports are already anonymous).
        processedEvents.save(new ProcessedEvent(eventId, HOUSEHOLD_DELETED, Instant.now()));
        log.info("HouseholdDeleted {}: {} report(s) of household {} anonymised",
                eventId, householdReports.size(), householdId);
    }
}
