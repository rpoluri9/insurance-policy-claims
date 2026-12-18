package com.insurance.claims.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stores every domain event as a document in MongoDB, giving the system a
 * durable, queryable event history (see {@link EventDocumentRepository}).
 * Wired in only when events.mongodb.enabled=true; the local in-memory
 * publisher stays the default so the app runs with no MongoDB server.
 * Storage failures are logged, never fatal to the business operation that
 * produced the event — the same contract as the HTTP publisher.
 */
public class MongoEventPublisher implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(MongoEventPublisher.class);

    private final EventDocumentRepository repository;

    public MongoEventPublisher(EventDocumentRepository repository) {
        this.repository = repository;
    }

    @Override
    public void publish(DomainEvent event) {
        try {
            repository.save(EventDocument.from(event));
            log.info("EVENT (mongodb publisher): type={} entity={}:{} stored",
                    event.getType(), event.getEntityType(), event.getEntityId());
        } catch (Exception ex) {
            log.warn("EVENT storage failed for type={}: {}", event.getType(), ex.getMessage());
        }
    }
}
