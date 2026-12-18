package com.insurance.claims.events;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Spring Data MongoDB repository for stored domain events. Derived query
 * methods cover the two access patterns the event history needs: "show me
 * everything that happened to this policy/claim" and "show me the latest
 * events of this type".
 */
public interface EventDocumentRepository extends MongoRepository<EventDocument, String> {

    List<EventDocument> findByEntityTypeAndEntityIdOrderByTimestampAsc(String entityType, String entityId);

    List<EventDocument> findTop50ByTypeOrderByTimestampDesc(String type);

    List<EventDocument> findTop50ByOrderByTimestampDesc();
}
