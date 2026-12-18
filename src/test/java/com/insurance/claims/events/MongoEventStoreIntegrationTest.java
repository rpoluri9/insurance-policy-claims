package com.insurance.claims.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Integration tests for the MongoDB event store against a real local
 * mongod (mongodb://localhost:27018). If no mongod is listening there the
 * tests skip via an assumption instead of failing, so the suite still runs
 * on machines without MongoDB; where mongod runs, they verify the real
 * publisher, repository queries, REST endpoint and end-to-end wiring.
 */
@SpringBootTest(properties = {
        "events.mongodb.enabled=true",
        "spring.data.mongodb.uri=mongodb://localhost:27018/insurance_events_test"
})
@AutoConfigureMockMvc
class MongoEventStoreIntegrationTest {

    @Autowired
    private EventPublisher publisher;

    @Autowired
    private EventDocumentRepository repository;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeAll
    static void requireLocalMongod() {
        boolean reachable;
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", 27018), 1000);
            reachable = true;
        } catch (Exception ex) {
            reachable = false;
        }
        Assumptions.assumeTrue(reachable,
                "No local mongod on port 27018; skipping MongoDB event store tests");
    }

    @BeforeEach
    void cleanEventStore() {
        repository.deleteAll();
    }

    @Test
    void publisherStoresEventsInMongoDb() {
        publisher.publish(new DomainEvent("POLICY_CREATED", "Policy", "POL-TEST-1", "health policy created"));
        publisher.publish(new DomainEvent("POLICY_STATUS_CHANGED", "Policy", "POL-TEST-1", "ACTIVE to CANCELLED"));
        publisher.publish(new DomainEvent("CLAIM_REGISTERED", "Claim", "CLM-TEST-1", "claim filed"));

        List<EventDocument> policyEvents =
                repository.findByEntityTypeAndEntityIdOrderByTimestampAsc("Policy", "POL-TEST-1");

        assertThat(policyEvents).hasSize(2);
        assertThat(policyEvents.get(0).getType()).isEqualTo("POLICY_CREATED");
        assertThat(policyEvents.get(0).getDetails()).isEqualTo("health policy created");
        assertThat(policyEvents.get(0).getEventId()).isNotBlank();
        assertThat(policyEvents.get(0).getTimestamp()).isNotNull();
        assertThat(policyEvents.get(1).getType()).isEqualTo("POLICY_STATUS_CHANGED");
        assertThat(repository.count()).isEqualTo(3);
    }

    @Test
    void queryByTypeReturnsMatchingEvents() {
        publisher.publish(new DomainEvent("CLAIM_SETTLED", "Claim", "CLM-1", "settled 1000"));
        publisher.publish(new DomainEvent("POLICY_CREATED", "Policy", "POL-1", "created"));
        publisher.publish(new DomainEvent("CLAIM_SETTLED", "Claim", "CLM-2", "settled 2000"));

        List<EventDocument> settled = repository.findTop50ByTypeOrderByTimestampDesc("CLAIM_SETTLED");

        assertThat(settled).hasSize(2);
        assertThat(settled).allMatch(e -> e.getType().equals("CLAIM_SETTLED"));
    }

    @Test
    @WithMockUser
    void eventsEndpointReturnsStoredEvents() throws Exception {
        publisher.publish(new DomainEvent("POLICY_CREATED", "Policy", "POL-API-1", "created via test"));

        mockMvc.perform(get("/api/events")
                        .param("entityType", "Policy")
                        .param("entityId", "POL-API-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("POLICY_CREATED"))
                .andExpect(jsonPath("$[0].entityId").value("POL-API-1"));
    }

    @Test
    @WithMockUser
    void policyCreationPublishesEventToMongoDb() throws Exception {
        MvcResult customerResult = mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Mongo","lastName":"Tester",
                                 "email":"mongo.tester@example.com","phone":"555-0300",
                                 "dateOfBirth":"1992-03-10","address":"1 Event Way"}"""))
                .andExpect(status().isCreated())
                .andReturn();
        long customerId = objectMapper
                .readTree(customerResult.getResponse().getContentAsString())
                .get("id").asLong();

        MvcResult policyResult = mockMvc.perform(post("/api/policies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"policyType":"HEALTH","coverageAmount":50000,
                                 "effectiveDate":"2026-01-01","renewalDate":"2027-01-01"}"""
                                .formatted(customerId)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode policy = objectMapper.readTree(policyResult.getResponse().getContentAsString());
        String policyNumber = policy.get("policyNumber").asText();

        List<EventDocument> events =
                repository.findByEntityTypeAndEntityIdOrderByTimestampAsc("Policy", policyNumber);
        assertThat(events).hasSize(1);
        assertThat(events.get(0).getType()).isEqualTo("POLICY_CREATED");
    }
}
