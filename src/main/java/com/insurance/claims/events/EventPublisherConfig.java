package com.insurance.claims.events;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Chooses the event publisher from configuration:
 * <ul>
 *   <li>events.mongodb.enabled=true — store events in MongoDB
 *       (durable, queryable event history)</li>
 *   <li>messaging.enabled=true with an endpoint — POST events as JSON
 *       to an external HTTP receiver</li>
 *   <li>otherwise — local in-memory publisher (the default; no broker,
 *       database or cloud account needed)</li>
 * </ul>
 */
@Configuration
public class EventPublisherConfig {

    @Bean
    public EventPublisher eventPublisher(
            @Value("${events.mongodb.enabled:false}") boolean mongoEnabled,
            @Value("${messaging.enabled:false}") boolean messagingEnabled,
            @Value("${messaging.endpoint:}") String endpoint,
            ObjectProvider<EventDocumentRepository> eventRepository) {
        if (mongoEnabled) {
            EventDocumentRepository repository = eventRepository.getIfAvailable();
            if (repository != null) {
                return new MongoEventPublisher(repository);
            }
        }
        if (messagingEnabled && endpoint != null && !endpoint.isBlank()) {
            return new HttpEventPublisher(endpoint);
        }
        return new LocalEventPublisher();
    }
}
