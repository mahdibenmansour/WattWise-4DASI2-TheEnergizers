package tn.esprit.wattwise.outage.messaging;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/** Access to the outbox. */
public interface OutboxEventRepository extends MongoRepository<OutboxEvent, String> {

    /** Events not sent yet, oldest first so they leave in the order they happened. */
    List<OutboxEvent> findByPublishedAtIsNullOrderByCreatedAtAsc();
}
