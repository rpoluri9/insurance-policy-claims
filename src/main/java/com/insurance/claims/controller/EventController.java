package com.insurance.claims.controller;

import com.insurance.claims.events.EventDocument;
import com.insurance.claims.events.EventDocumentRepository;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Reads the domain-event history stored in MongoDB. Examples:
 * GET /api/events?entityType=Policy&amp;entityId=POL-1001 — everything that
 * happened to one policy, oldest first.
 * GET /api/events?type=CLAIM_SETTLED — latest settlement events.
 * GET /api/events — latest 50 events of any type.
 * Requires the same HTTP Basic auth as every /api/** endpoint. When the
 * MongoDB event store is not enabled, returns 503 with an explanation
 * instead of failing obscurely.
 */
@RestController
@RequestMapping("/api/events")
public class EventController {

    private final ObjectProvider<EventDocumentRepository> repository;
    private final boolean mongoEnabled;

    public EventController(ObjectProvider<EventDocumentRepository> repository,
                           @Value("${events.mongodb.enabled:false}") boolean mongoEnabled) {
        this.repository = repository;
        this.mongoEnabled = mongoEnabled;
    }

    @GetMapping
    public ResponseEntity<?> listEvents(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String entityId,
            @RequestParam(required = false) String type) {
        EventDocumentRepository repo = repository.getIfAvailable();
        if (!mongoEnabled || repo == null) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "error", "MongoDB event store is not enabled",
                    "hint", "Set events.mongodb.enabled=true and spring.data.mongodb.uri to a running MongoDB"));
        }
        List<EventDocument> events;
        if (entityType != null && entityId != null) {
            events = repo.findByEntityTypeAndEntityIdOrderByTimestampAsc(entityType, entityId);
        } else if (type != null) {
            events = repo.findTop50ByTypeOrderByTimestampDesc(type);
        } else {
            events = repo.findTop50ByOrderByTimestampDesc();
        }
        return ResponseEntity.ok(events);
    }
}
