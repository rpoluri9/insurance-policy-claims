package com.insurance.claims.events;

import java.time.LocalDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * MongoDB document form of a {@link DomainEvent}. Domain events are
 * append-only, semi-structured audit data with no joins, which makes a
 * document store a natural fit: the relational database (MySQL) keeps the
 * transactional policy/claim data, and MongoDB keeps the event history
 * that downstream consumers and support staff query by entity or type.
 */
@Document(collection = "domain_events")
public class EventDocument {

    @Id
    private String eventId;

    @Indexed
    private String type;

    @Indexed
    private String entityType;

    @Indexed
    private String entityId;

    private LocalDateTime timestamp;

    private String details;

    public EventDocument() {
    }

    public EventDocument(String eventId, String type, String entityType,
                         String entityId, LocalDateTime timestamp, String details) {
        this.eventId = eventId;
        this.type = type;
        this.entityType = entityType;
        this.entityId = entityId;
        this.timestamp = timestamp;
        this.details = details;
    }

    public static EventDocument from(DomainEvent event) {
        return new EventDocument(event.getEventId(), event.getType(),
                event.getEntityType(), event.getEntityId(),
                event.getTimestamp(), event.getDetails());
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    public String getEntityId() {
        return entityId;
    }

    public void setEntityId(String entityId) {
        this.entityId = entityId;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }
}
