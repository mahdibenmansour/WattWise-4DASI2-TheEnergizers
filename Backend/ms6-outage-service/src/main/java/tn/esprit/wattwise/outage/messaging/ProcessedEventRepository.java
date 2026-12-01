package tn.esprit.wattwise.outage.messaging;

import org.springframework.data.mongodb.repository.MongoRepository;

/** Access to the processed eventIds (existsById tells us if we saw an event before). */
public interface ProcessedEventRepository extends MongoRepository<ProcessedEvent, String> {
}
